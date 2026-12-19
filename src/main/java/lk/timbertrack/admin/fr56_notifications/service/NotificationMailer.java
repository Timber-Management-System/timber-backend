package lk.timbertrack.admin.fr56_notifications.service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * FR-56.5: e-mails a notification after the database commit, on a background thread, and records the delivery
 * status (SENT or FAILED) on the notification. A mail error never undoes the business change.
 */
@Component
public class NotificationMailer {

    private static final Logger log = LoggerFactory.getLogger(NotificationMailer.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final JdbcTemplate jdbc;
    private final String from;
    private final String frontendUrl;
    private final boolean waitForSend;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "notification-mailer");
        t.setDaemon(true);
        return t;
    });

    public NotificationMailer(ObjectProvider<JavaMailSender> mailSender, JdbcTemplate jdbc,
            @Value("${timbertrack.auth.mail-from:TimberTrack <no-reply@timbertrack.local>}") String from,
            @Value("${timbertrack.auth.frontend-url:http://localhost:3000}") String frontendUrl,
            @Value("${timbertrack.notifications.wait-for-email:false}") boolean waitForSend) {
        this.mailSender = mailSender;
        this.waitForSend = waitForSend;
        this.jdbc = jdbc;
        this.from = from;
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
    }

    public void sendAfterCommit(Long notificationId, String to, String title, String message, String link) {
        Runnable send = () -> send(notificationId, to, title, message, link);
        Runnable job = waitForSend ? () -> sendAndWait(send) : () -> executor.execute(send);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    job.run();
                }
            });
        } else {
            job.run();
        }
    }

    /**
     * Tests only (timbertrack.notifications.wait-for-email): the caller waits until this e-mail is sent, so the
     * status is known right away and does not depend on e-mails queued by earlier tests. The send still runs on
     * the mailer thread, so its status update is committed in its own connection.
     */
    private void sendAndWait(Runnable send) {
        try {
            executor.submit(send).get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException ex) {
            log.warn("Notification e-mail failed: {}", ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage());
        }
    }

    private void send(Long notificationId, String to, String title, String message, String link) {
        String status = "FAILED";
        try {
            JavaMailSender sender = mailSender.getIfAvailable();
            if (sender != null && to != null) {
                SimpleMailMessage mail = new SimpleMailMessage();
                mail.setFrom(from);
                mail.setTo(to);
                mail.setSubject("TimberTrack: " + title);
                String open = link == null || link.isBlank() ? "" : "\n\nOpen: " + frontendUrl + (link.startsWith("/") ? link : "/" + link);
                mail.setText((message == null ? title : message) + open
                        + "\n\nYou can change which e-mails you receive under Notifications > My preferences.\n\nTimberTrack");
                sender.send(mail);
                status = "SENT";
            }
        } catch (RuntimeException ex) {
            log.warn("Notification {} e-mail failed: {}", notificationId, ex.getMessage());
        }
        jdbc.update("UPDATE admin.notifications SET email_status = ?, emailed_at = CASE WHEN ? = 'SENT' THEN now() END, "
                + "updated_at = now(), version = version + 1 WHERE id = ?", status, status, notificationId);
    }
}
