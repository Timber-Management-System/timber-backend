package lk.timbertrack.useraccess.fr01_authentication.api;

import lk.timbertrack.core.web.ApiPaths;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registers the FR-01.12 password-change guard on the API, except the /auth endpoints. */
@Configuration
public class AuthWebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new PasswordChangeGuard())
                .addPathPatterns(ApiPaths.V1 + "/**")
                .excludePathPatterns(ApiPaths.V1 + "/auth/**");
    }
}
