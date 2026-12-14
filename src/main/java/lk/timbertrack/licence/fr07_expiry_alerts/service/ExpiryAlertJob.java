package lk.timbertrack.licence.fr07_expiry_alerts.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * FR-07 scheduled job. ShedLock makes sure only one server runs it at a time (table admin.shedlock).
 * Turned off in tests with timbertrack.jobs.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "timbertrack.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class ExpiryAlertJob {

    private static final Logger log = LoggerFactory.getLogger(ExpiryAlertJob.class);

    @Scheduled(cron = "${timbertrack.jobs.expiry-alert.cron:0 0 6 * * *}", zone = "Asia/Colombo")
    @SchedulerLock(name = "fr07_expiry_alerts-expiry-alert", lockAtMostFor = "PT30M")
    public void run() {
        // TODO(FR-07): Every morning: find licences, felling permits, transport permits, permit documents, vehicle insurance and driver licences that expire in 30, 14, 7 or 0 days; insert one expiry_alerts row per (document, threshold) with ON CONFLICT DO NOTHING; create a notification for each new row.
        log.debug("ExpiryAlertJob ran: not built yet");
    }
}
