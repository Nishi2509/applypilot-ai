package com.applypilot.dashboard.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.ByteBuffer;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class DashboardServiceTest {
    @Test
    void countsOnlyThisUsersActiveDraftsAndConfirmedSends() {
        DriverManagerDataSource source = new DriverManagerDataSource("jdbc:h2:mem:dashboard-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        JdbcTemplate jdbc = new JdbcTemplate(source);
        jdbc.execute("CREATE TABLE jobs (id INT PRIMARY KEY)");
        jdbc.execute("CREATE TABLE job_matches (user_id BINARY(16))");
        jdbc.execute("CREATE TABLE applications (user_id BINARY(16), status VARCHAR(30), recipient_email VARCHAR(320), sent_at TIMESTAMP, deleted_at TIMESTAMP)");

        UUID userId = UUID.randomUUID();
        UUID anotherUser = UUID.randomUUID();
        jdbc.update("INSERT INTO jobs (id) VALUES (1), (2)");
        jdbc.update("INSERT INTO job_matches (user_id) VALUES (?)", bytes(userId));
        add(jdbc, userId, "PENDING_APPROVAL", "one@example.com", false, false);
        add(jdbc, userId, "PENDING_APPROVAL", "two@example.com", false, false);
        add(jdbc, userId, "PENDING_APPROVAL", "deleted@example.com", false, true);
        add(jdbc, userId, "APPROVED", "ready@example.com", false, false);
        add(jdbc, userId, "SENT", "sent@example.com", true, false);
        add(jdbc, userId, "INTERVIEW", "interview@example.com", true, false);
        add(jdbc, userId, "SUCCESS", null, false, false);
        add(jdbc, anotherUser, "PENDING_APPROVAL", "other@example.com", false, false);

        var summary = new DashboardService(jdbc).summary(userId);
        assertEquals(2, summary.jobsDiscovered());
        assertEquals(1, summary.jobsMatched());
        assertEquals(2, summary.pendingApprovals());
        assertEquals(2, summary.emailsSent());
        assertEquals(1, summary.interviews());
        assertEquals(1, summary.offers());
    }

    private static void add(JdbcTemplate jdbc, UUID userId, String status, String recipient, boolean sent, boolean deleted) {
        Timestamp now = Timestamp.from(Instant.parse("2026-12-02T10:00:00Z"));
        jdbc.update("INSERT INTO applications (user_id,status,recipient_email,sent_at,deleted_at) VALUES (?,?,?,?,?)",
            bytes(userId), status, recipient, sent ? now : null, deleted ? now : null);
    }

    private static byte[] bytes(UUID id) {
        return ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();
    }
}
