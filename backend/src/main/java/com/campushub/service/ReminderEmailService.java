package com.campushub.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ReminderEmailService {

    private static final Logger log = LoggerFactory.getLogger(ReminderEmailService.class);

    private final JdbcTemplate jdbc;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final String username;

    public ReminderEmailService(JdbcTemplate jdbc,
                                ObjectProvider<JavaMailSender> mailSender,
                                @Value("${spring.mail.username:}") String username) {
        this.jdbc = jdbc;
        this.mailSender = mailSender;
        this.username = username == null ? "" : username.trim();
    }

    public boolean isConfigured() {
        return !username.isEmpty() && mailSender.getIfAvailable() != null;
    }

    public int sendPending() {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT n.notification_id, u.email, u.full_name, n.message "
                        + "FROM notifications n JOIN users u ON u.user_id = n.user_id "
                        + "WHERE n.notification_type = 'reminder' AND n.email_sent = FALSE "
                        + "AND n.created_at > (CURRENT_TIMESTAMP - INTERVAL 45 MINUTE) ORDER BY n.notification_id LIMIT 200");
        jdbc.update("UPDATE notifications SET email_sent = TRUE WHERE notification_type = 'reminder' AND email_sent = FALSE "
                + "AND created_at <= (CURRENT_TIMESTAMP - INTERVAL 45 MINUTE)");
        if (rows.isEmpty()) {
            return 0;
        }
        if (!isConfigured()) {
            for (Map<String, Object> r : rows) {
                jdbc.update("UPDATE notifications SET email_sent = TRUE WHERE notification_id = ?", r.get("notification_id"));
            }
            return 0;
        }
        JavaMailSender sender = mailSender.getIfAvailable();
        int sent = 0;
        for (Map<String, Object> r : rows) {
            try {
                SimpleMailMessage mail = new SimpleMailMessage();
                mail.setFrom(username);
                mail.setTo(String.valueOf(r.get("email")));
                mail.setSubject("CampusHub: your event starts soon");
                mail.setText("Hi " + r.get("full_name") + ",\n\n" + r.get("message")
                        + "\n\nSee you there!\nCampusHub - May University in Cairo");
                sender.send(mail);
                jdbc.update("UPDATE notifications SET email_sent = TRUE WHERE notification_id = ?", r.get("notification_id"));
                sent++;
            } catch (RuntimeException ex) {
                log.warn("Reminder email failed for notification {}: {}", r.get("notification_id"), ex.getMessage());
            }
        }
        return sent;
    }
}
