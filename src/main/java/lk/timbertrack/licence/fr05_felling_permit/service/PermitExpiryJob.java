package lk.timbertrack.licence.fr05_felling_permit.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** FR-05: just after midnight (Asia/Colombo) permits whose last day has passed become EXPIRED. One server runs it (ShedLock). */
@Component
@ConditionalOnProperty(name = "timbertrack.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class PermitExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(PermitExpiryJob.class);

    private final FellingPermitService permits;

    public PermitExpiryJob(FellingPermitService permits) {
        this.permits = permits;
    }

    @Scheduled(cron = "${timbertrack.jobs.permit-expiry.cron:0 5 0 * * *}", zone = "Asia/Colombo")
    @SchedulerLock(name = "fr05_felling_permit-expiry", lockAtMostFor = "PT30M")
    public void run() {
        int expired = permits.expireLapsed();
        if (expired > 0) {
            log.info("Felling permits expired: {}", expired);
        }
    }
}
