package lk.timbertrack.licence.fr08_transport_permit.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** FR-08: just after midnight (Asia/Colombo) transport permits past their last day become EXPIRED (BR-06). One server runs it. */
@Component
@ConditionalOnProperty(name = "timbertrack.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class TransportPermitExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(TransportPermitExpiryJob.class);

    private final TransportPermitService permits;

    public TransportPermitExpiryJob(TransportPermitService permits) {
        this.permits = permits;
    }

    @Scheduled(cron = "${timbertrack.jobs.transport-permit-expiry.cron:0 6 0 * * *}", zone = "Asia/Colombo")
    @SchedulerLock(name = "fr08_transport_permit-expiry", lockAtMostFor = "PT30M")
    public void run() {
        int expired = permits.expireLapsed();
        if (expired > 0) {
            log.info("Transport permits expired: {}", expired);
        }
    }
}
