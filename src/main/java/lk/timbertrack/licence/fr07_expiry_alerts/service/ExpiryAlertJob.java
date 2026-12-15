package lk.timbertrack.licence.fr07_expiry_alerts.service;

import lk.timbertrack.core.time.CompanyClock;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * FR-07: every morning at 06:00 Asia/Colombo raise the 30 / 14 / 7 day and expired alerts. ShedLock makes sure only one
 * server runs it at a time (table admin.shedlock). Turned off in tests with timbertrack.jobs.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "timbertrack.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class ExpiryAlertJob {

    private static final Logger log = LoggerFactory.getLogger(ExpiryAlertJob.class);

    private final ExpiryAlertService alerts;

    public ExpiryAlertJob(ExpiryAlertService alerts) {
        this.alerts = alerts;
    }

    @Scheduled(cron = "${timbertrack.jobs.expiry-alert.cron:0 0 6 * * *}", zone = "Asia/Colombo")
    @SchedulerLock(name = "fr07_expiry_alerts-expiry-alert", lockAtMostFor = "PT30M")
    public void run() {
        int created = alerts.generate(CompanyClock.today());
        log.info("Expiry alerts raised: {}", created);
    }
}
