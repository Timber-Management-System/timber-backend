package lk.timbertrack.core.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings under "timbertrack:" in application.yml. Values come from environment variables (see .env.example). */
@ConfigurationProperties(prefix = "timbertrack")
public record AppProperties(Cors cors, Security security, Files files, Dev dev, Bootstrap bootstrap) {

    /**
     * allowedOrigins: the frontend origins. allowLocalhost (dev profile): also any http://localhost or 127.0.0.1 port, so
     * a frontend on 3001 or reached as 127.0.0.1 can sign in too.
     */
    public record Cors(List<String> allowedOrigins, Boolean allowLocalhost) {
    }

    public record Security(String cookieSameSite, boolean cookieSecure, int loginAttemptsPerMinute) {
    }

    public record Files(String root, int maxUploadMb) {
    }

    /**
     * Dev profile accounts (core/dev/DevDataSeeder). roleAccounts: also one account per role and a portal customer.
     * resetOnStart: put the dev accounts back (password, unlocked, no MFA) on every start-up.
     */
    public record Dev(String adminEmail, String adminPassword, Boolean roleAccounts, Boolean resetOnStart) {
    }

    /** First admin for a server that has none yet (core/security/FirstAdminBootstrap). Empty = off. */
    public record Bootstrap(String adminEmail, String adminPassword) {
    }
}
