package com.campushub.config;

import com.campushub.service.ProcedureService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class MaintenanceJobs {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceJobs.class);
    private static final int PENDING_MINUTES = 15;
    private static final int REMINDER_MINUTES = 30;
    private static final java.time.ZoneId CAMPUS_ZONE = java.time.ZoneId.of("Africa/Cairo");

    private final ProcedureService procedures;
    private final com.campushub.service.ReminderEmailService reminderEmails;

    public MaintenanceJobs(ProcedureService procedures, com.campushub.service.ReminderEmailService reminderEmails) {
        this.procedures = procedures;
        this.reminderEmails = reminderEmails;
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 20_000)
    public void run() {
        try {
            int expired = procedures.expireStaleBookings(PENDING_MINUTES);
            int closed = procedures.closeFinishedEvents();
            if (expired > 0 || closed > 0) {
                log.info("Maintenance: {} stale booking(s) expired, {} event(s) completed.", expired, closed);
            }
            int reminded = procedures.sendEventReminders(java.time.LocalDateTime.now(CAMPUS_ZONE), REMINDER_MINUTES);
            if (reminded > 0) {
                log.info("Maintenance: {} event reminder(s) sent.", reminded);
            }
            int emailed = reminderEmails.sendPending();
            if (emailed > 0) {
                log.info("Maintenance: {} reminder email(s) sent.", emailed);
            }
        } catch (RuntimeException ex) {
            log.warn("Maintenance job failed: {}", ex.getMessage());
        }
    }
}
