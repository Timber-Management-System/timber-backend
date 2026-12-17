package lk.timbertrack.sales.fr40_credit_control.service;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Sends a payment reminder to the customer after the database commit, on a background thread. A mail error is logged
 * and never undoes the reminder record (the credit_events row shows it was sent).
 */
@Component
public class CreditReminderMailer {

    private static final Logger log = LoggerFactory.getLogger(CreditReminderMailer.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "credit-reminder-mailer");
        t.setDaemon(true);
        return t;
    });

    public CreditReminderMailer(ObjectProvider<JavaMailSender> mailSender,
            @Value("${timbertrack.auth.mail-from:TimberTrack <no-reply@timbertrack.local>}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    public void sendAfterCommit(String to, String subject, String text) {
        Runnable job = () -> executor.execute(() -> send(to, subject, text));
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

    private void send(String to, String subject, String text) {
        try {
            JavaMailSender sender = mailSender.getIfAvailable();
            if (sender == null) {
                log.info("No mail server configured; payment reminder to {} not e-mailed", to);
                return;
            }
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(from);
            mail.setTo(to);
            mail.setSubject(subject);
            mail.setText(text);
            sender.send(mail);
        } catch (RuntimeException ex) {
            log.warn("Payment reminder to {} failed: {}", to, ex.getMessage());
        }
    }
}
