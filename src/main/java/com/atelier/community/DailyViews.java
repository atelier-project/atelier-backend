package com.atelier.community;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class DailyViews {
    public enum Target { POST, NOTICE }
    private record Visit(Target target, long id, String visitor) {}

    private final JdbcClient db;
    private final RequestMember members;
    private LocalDate day;
    private final Set<Visit> visits = ConcurrentHashMap.newKeySet();

    private synchronized boolean reserve(LocalDate today, Visit visit) {
        if (!today.equals(day)) {
            visits.clear();
            day = today;
        }
        return visits.add(visit);
    }

    public boolean count(Target target, long id, HttpServletRequest request) {
        Long viewer = members.viewer(request.getUserPrincipal());
        String visitor = viewer == null ? "session:" + request.getSession().getId() : "member:" + viewer;
        var visit = new Visit(target, id, visitor);
        var today = PostService.now().toLocalDate();
        if (!reserve(today, visit)) return false;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                synchronized (DailyViews.this) {
                    if (status != STATUS_COMMITTED && today.equals(day)) visits.remove(visit);
                }
            }
        });
        String sql = target == Target.POST
                ? "update general_post set view_count=view_count+1 where id=? and deleted_at is null"
                : "update notice set view_count=view_count+1 where id=? and deleted_at is null";
        return db.sql(sql).param(id).update() == 1;
    }
}
