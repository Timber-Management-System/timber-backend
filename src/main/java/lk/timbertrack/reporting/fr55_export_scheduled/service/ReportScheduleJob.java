package lk.timbertrack.reporting.fr55_export_scheduled.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * FR-55 scheduled job. ShedLock makes sure only one server runs it at a time (table admin.shedlock).
 * Turned off in tests with timbertrack.jobs.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "timbertrack.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class ReportScheduleJob {

    private static final Logger log = LoggerFactory.getLogger(ReportScheduleJob.class);

    @Scheduled(cron = "${timbertrack.jobs.report-schedule.cron:0 */5 * * * *}", zone = "Asia/Colombo")
    @SchedulerLock(name = "fr55_export_scheduled-report-schedule", lockAtMostFor = "PT30M")
    public void run() {
        // TODO(FR-55): Every 5 minutes: find active report_schedules with next_run_at <= now, insert a QUEUED report_runs row, build the file, email the recipients, set DELIVERED or FAILED (retry up to 3 attempts), move next_run_at forward.
        log.debug("ReportScheduleJob ran: not built yet");
    }
}
