package com.atelier.community;

import org.springframework.web.server.ResponseStatusException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.zip.ZipInputStream;
import static org.springframework.http.HttpStatus.UNSUPPORTED_MEDIA_TYPE;

final class UploadFormat {
    private UploadFormat() {}

    static String detect(String name, byte[] bytes, boolean attachment) {
        String ext = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        String magic = HexFormat.of().formatHex(bytes, 0, Math.min(16, bytes.length));
        if (name.lastIndexOf('.') < 1) throw new ResponseStatusException(UNSUPPORTED_MEDIA_TYPE);
        if ((ext.equals("jpg") || ext.equals("jpeg")) && magic.startsWith("ffd8ff")) return "image/jpeg";
        if (ext.equals("png") && magic.startsWith("89504e470d0a1a0a")) return "image/png";
        if (!attachment) {
            if (ext.equals("gif") && (magic.startsWith("474946383761") || magic.startsWith("474946383961")))
                return "image/gif";
            if (ext.equals("webp") && magic.matches("52494646.{8}57454250565038..")) return "image/webp";
        } else {
            if (ext.equals("pdf") && magic.startsWith("255044462d")) return "application/pdf";
            if (ext.equals("hwp") && magic.startsWith("d0cf11e0a1b11ae1")) return "application/x-hwp";
            String entry = switch (ext) {
                case "docx" -> "word/document.xml";
                case "xlsx" -> "xl/workbook.xml";
                case "pptx" -> "ppt/presentation.xml";
                default -> null;
            };
            if (entry != null && contains(bytes, entry)) return "application/octet-stream";
        }
        throw new ResponseStatusException(UNSUPPORTED_MEDIA_TYPE);
    }

    private static boolean contains(byte[] bytes, String name) {
        try (var zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            byte[] buffer = new byte[8192];
            long total = 0;
            for (var e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                if (name.equals(e.getName())) return true;
                int read;
                while ((read = zip.read(buffer)) > 0) {
                    total += read;
                    if (total > 64L * 1024 * 1024) return false;
                }
            }
        } catch (IOException | IllegalArgumentException ignored) {
            return false;
        }
        return false;
    }
}
