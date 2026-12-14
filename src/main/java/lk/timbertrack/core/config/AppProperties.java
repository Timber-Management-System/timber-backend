package lk.timbertrack.core.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings under "timbertrack:" in application.yml. Values come from environment variables (see .env.example). */
@ConfigurationProperties(prefix = "timbertrack")
public record AppProperties(Cors cors, Security security, Files files, Dev dev) {

    public record Cors(List<String> allowedOrigins) {
    }

    public record Security(String cookieSameSite, boolean cookieSecure, int loginAttemptsPerMinute) {
    }

    public record Files(String root, int maxUploadMb) {
    }

    public record Dev(String adminEmail, String adminPassword) {
    }
}
