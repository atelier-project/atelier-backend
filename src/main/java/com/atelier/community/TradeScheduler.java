package com.atelier.community;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.function.LongConsumer;

@Component
@RequiredArgsConstructor
@Slf4j
class TradeScheduler {
    private final JdbcTemplate db;
    private final TradeService trades;

    @Scheduled(fixedDelayString = "${atelier.trade.scan-ms:5000}")
    void scan() {
        process("""
                SELECT id FROM trade_listing WHERE status IN ('ACTIVE','SCHEDULED') AND ends_at<=?
                ORDER BY ends_at,id LIMIT 100
                """, trades::settleAuction);
        process("""
                SELECT id FROM trade_order WHERE status='PENDING' AND due_at<=?
                ORDER BY due_at,id LIMIT 100
                """, trades::expire);
    }

    private void process(String sql, LongConsumer action) {
        for (long id : db.queryForList(sql, Long.class, PostService.now())) {
            try {
                action.accept(id);
            } catch (RuntimeException exception) {
                log.warn("Trade scheduler could not process row {}", id, exception);
            }
        }
    }
}
