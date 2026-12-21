package com.atelier.common;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.concurrent.ConcurrentHashMap;

/** 같은 사람이 같은 날 같은 글을 다시 조회하면 조회수를 올리지 않기 위한 서버 메모리 기록. */
@Component
public class ViewTracker {

    private final ConcurrentHashMap<String, LocalDate> views = new ConcurrentHashMap<>();

    /** 오늘 처음 조회한 경우에만 true. */
    public boolean firstViewToday(String type, long targetId, String viewerKey) {
        LocalDate today = LocalDate.now();
        LocalDate previous = views.put(type + ":" + targetId + ":" + viewerKey, today);
        return !today.equals(previous);
    }

    public static String viewerKey(HttpServletRequest request, LoginMember member) {
        if (member != null) {
            return "m" + member.id();
        }
        return "s" + request.getSession(true).getId();
    }

    @Scheduled(cron = "0 0 0 * * *")
    public void evictOld() {
        LocalDate today = LocalDate.now();
        views.entrySet().removeIf(e -> !today.equals(e.getValue()));
    }
}
