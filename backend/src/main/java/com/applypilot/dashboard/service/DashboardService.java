package com.applypilot.dashboard.service;

import com.applypilot.dashboard.dto.DashboardSummaryResponse;
import java.nio.ByteBuffer;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {
    private final JdbcTemplate jdbc;

    public DashboardService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public DashboardSummaryResponse summary(UUID userId) {
        byte[] userIdBytes = ByteBuffer.allocate(16)
            .putLong(userId.getMostSignificantBits())
            .putLong(userId.getLeastSignificantBits())
            .array();
        return new DashboardSummaryResponse(
            count("SELECT COUNT(*) FROM jobs"),
            count("SELECT COUNT(*) FROM job_matches WHERE user_id=?", userIdBytes),
            count("SELECT COUNT(*) FROM applications WHERE user_id=? AND status='PENDING_APPROVAL' AND recipient_email IS NOT NULL AND sent_at IS NULL AND deleted_at IS NULL", userIdBytes),
            count("SELECT COUNT(*) FROM applications WHERE user_id=? AND recipient_email IS NOT NULL AND sent_at IS NOT NULL AND deleted_at IS NULL", userIdBytes),
            count("SELECT COUNT(*) FROM applications WHERE user_id=? AND status='INTERVIEW' AND deleted_at IS NULL", userIdBytes),
            count("SELECT COUNT(*) FROM applications WHERE user_id=? AND status='SUCCESS' AND deleted_at IS NULL", userIdBytes)
        );
    }

    private long count(String sql, Object... args) {
        Long result = jdbc.queryForObject(sql, Long.class, args);
        return result == null ? 0 : result;
    }
}
