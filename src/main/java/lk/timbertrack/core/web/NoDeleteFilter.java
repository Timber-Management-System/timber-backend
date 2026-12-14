package lk.timbertrack.core.web;

import lk.timbertrack.businessrules.BusinessRuleCode;
import lk.timbertrack.businessrules.br09_no_delete.NoDeletePolicy;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** BR-09: any DELETE on the API gets 405 DELETE_NOT_ALLOWED before it reaches a controller. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class NoDeleteFilter extends OncePerRequestFilter {

    private final JsonErrorWriter errors;

    public NoDeleteFilter(JsonErrorWriter errors) {
        this.errors = errors;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"DELETE".equalsIgnoreCase(request.getMethod()) || !request.getRequestURI().startsWith(ApiPaths.V1);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("Allow", "GET, POST, PUT");
        errors.write(response, BusinessRuleCode.DELETE_NOT_ALLOWED, NoDeletePolicy.MESSAGE);
    }
}
