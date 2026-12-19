package lk.timbertrack.reporting.fr55_export_scheduled.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * FR-55: every 5 minutes run the schedules that are due, e-mail the files and retry failed scheduled runs (at most 3
 * attempts). ShedLock makes sure only one server runs it at a time (table admin.shedlock). Turned off in tests with
 * timbertrack.jobs.enabled=false.
 */
@Component
@ConditionalOnProperty(name = "timbertrack.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class ReportScheduleJob {

    private static final Logger log = LoggerFactory.getLogger(ReportScheduleJob.class);

    private final ReportRunService runs;

    public ReportScheduleJob(ReportRunService runs) {
        this.runs = runs;
    }

    @Scheduled(cron = "${timbertrack.jobs.report-schedule.cron:0 */5 * * * *}", zone = "Asia/Colombo")
    @SchedulerLock(name = "fr55_export_scheduled-report-schedule", lockAtMostFor = "PT30M")
    public void run() {
        int done = runs.runDue();
        if (done > 0) {
            log.info("Scheduled reports run or retried: {}", done);
        }
    }
}
