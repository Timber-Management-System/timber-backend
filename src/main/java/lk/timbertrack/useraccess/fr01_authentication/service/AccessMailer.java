package lk.timbertrack.useraccess.fr01_authentication.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import lk.timbertrack.useraccess.fr01_authentication.domain.UserAccount;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Sends the FR-01 / FR-02 account e-mails (reset code, invite). Mail goes out on a background thread after the
 * database commit, so the response time does not show whether an e-mail exists, and a mail error never undoes the
 * change. The code is never written to the log.
 */
@Component
public class AccessMailer {

    private static final Logger log = LoggerFactory.getLogger(AccessMailer.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final String from;
    private final String frontendUrl;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "access-mailer");
        t.setDaemon(true);
        return t;
    });

    public AccessMailer(ObjectProvider<JavaMailSender> mailSender,
            @Value("${timbertrack.auth.mail-from:TimberTrack <no-reply@timbertrack.local>}") String from,
            @Value("${timbertrack.auth.frontend-url:http://localhost:3000}") String frontendUrl) {
        this.mailSender = mailSender;
        this.from = from;
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
    }

    /** Reset code (forgot password, admin "send link") or invite (new user sets their first password). */
    public void sendCode(UserAccount user, String code, Duration validFor, boolean invite) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject(invite ? "Your TimberTrack account" : "Your TimberTrack password reset code");
        String link = frontendUrl + "/reset-password?email=" + URLEncoder.encode(user.getEmail(), StandardCharsets.UTF_8)
                + "&code=" + code;
        String intro = invite
                ? "An account was created for you in TimberTrack. Set your password to sign in."
                : "We received a request to reset your TimberTrack password.";
        message.setText("Hello " + user.getFullName() + ",\n\n" + intro + "\n\n"
                + "Your code: " + code + "\n"
                + "It works once and expires in " + describe(validFor) + ".\n\n"
                + "Or open this link: " + link + "\n\n"
                + "If you did not expect this e-mail, you can ignore it.\n\nTimberTrack");
        Runnable send = () -> send(message);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executor.execute(send);
                }
            });
        } else {
            executor.execute(send);
        }
    }

    private void send(SimpleMailMessage message) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("Mail is not configured (spring.mail.host): the account e-mail \"{}\" was not sent", message.getSubject());
            return;
        }
        try {
            sender.send(message);
        } catch (MailException ex) {
            log.warn("Could not send the account e-mail \"{}\": {}", message.getSubject(), ex.getMessage());
        }
    }

    private static String describe(Duration d) {
        return d.toHours() >= 1 ? d.toHours() + " hours" : d.toMinutes() + " minutes";
    }
}
