package com.atelier.community;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
class ContentRetention {
    private static final int BATCH = 100;
    private final RetentionMapper mapper;
    private final UploadStore uploads;
    private final TransactionTemplate transactions;

    enum Target {
        COMMENT("comment"), POST("general_post", "GENERAL_POST_IMAGE"),
        NOTICE("notice", "NOTICE_IMAGE", "NOTICE_ATTACHMENT"), FAQ("faq");

        final String table;
        final List<String> types;

        Target(String table, String... types) {
            this.table = table;
            this.types = List.of(types);
        }
    }

    @Scheduled(cron = "${atelier.retention.cron:0 30 3 * * *}", zone = "Asia/Seoul")
    public void run() {
        purge(PostService.now());
    }

    void purge(LocalDateTime now) {
        LocalDateTime cutoff = now.minusDays(30);
        for (Target target : Target.values()) {
            int count;
            do {
                count = transactions.execute(status -> deleteBatch(target, cutoff));
                if (count > 0) log.info("Removed {} expired rows from {}", count, target.table);
            } while (count == BATCH);
        }
    }

    private int deleteBatch(Target target, LocalDateTime cutoff) {
        // Only enum constants supply SQL identifiers. Lock parents before touching their files.
        var ids = mapper.lockExpired(target.table, cutoff, BATCH);
        if (ids.isEmpty()) return 0;
        if (!target.types.isEmpty()) uploads.removeLinked(target.types, ids);
        return mapper.delete(target.table, ids, cutoff);
    }
}
