package lk.timbertrack.core.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** API docs at /swagger-ui.html (dev and test servers only; turned off in prod). */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI timberTrackOpenApi() {
        return new OpenAPI().info(new Info()
                .title("TimberTrack API")
                .version("v1")
                .description("Session cookie auth: call GET /api/v1/auth/csrf, then POST /api/v1/auth/login with the X-XSRF-TOKEN header."));
    }
}
