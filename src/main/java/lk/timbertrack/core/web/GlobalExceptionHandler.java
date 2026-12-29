package lk.timbertrack.core.web;

import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.ErrorCode;
import lk.timbertrack.core.error.PlatformErrorCode;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Turns every exception into the one ApiError body. Never leaks stack traces or SQL to the client. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> api(ApiException ex) {
        if (ex.getCode().httpStatus() >= 500) {
            log.warn("{}: {}", ex.getCode().name(), ex.getMessage());
        }
        return ResponseEntity.status(ex.getCode().httpStatus())
                .body(new ApiError(ex.getCode().name(), ex.getMessage(), List.of(), MDC.get(TraceIdFilter.MDC_KEY), ex.getDetails()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex) {
        List<ApiError.FieldErrorItem> fields = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> new ApiError.FieldErrorItem(f.getField(), f.getDefaultMessage()))
                .toList();
        return body(PlatformErrorCode.VALIDATION_FAILED, "Some fields are not valid", fields);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ApiError> invalidParameters(HandlerMethodValidationException ex) {
        return body(PlatformErrorCode.VALIDATION_FAILED, "Some parameters are not valid", List.of());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiError> constraint(ConstraintViolationException ex) {
        List<ApiError.FieldErrorItem> fields = ex.getConstraintViolations().stream()
                .map(v -> new ApiError.FieldErrorItem(v.getPropertyPath().toString(), v.getMessage()))
                .toList();
        return body(PlatformErrorCode.VALIDATION_FAILED, "Some fields are not valid", fields);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
        MissingServletRequestParameterException.class})
    ResponseEntity<ApiError> badRequest(Exception ex) {
        return body(PlatformErrorCode.VALIDATION_FAILED, "The request is not valid: check the JSON body and parameters", List.of());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<ApiError> optimisticLock(ObjectOptimisticLockingFailureException ex) {
        return body(PlatformErrorCode.VERSION_CONFLICT, "Someone else saved this record first. Reload it and try again.", List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> dataConflict(DataIntegrityViolationException ex) {
        String constraint = constraintName(ex);
        log.info("Data integrity violation on {}", constraint);
        if (constraint != null && constraint.startsWith("ck_") && constraint.endsWith("_maker_checker")) {
            return body(lk.timbertrack.businessrules.BusinessRuleCode.SELF_APPROVAL_NOT_ALLOWED,
                    "BR-07: the person who created a record cannot approve it", List.of());
        }
        String message = constraint == null
                ? "The change conflicts with existing data"
                : "The change conflicts with existing data (" + constraint + ")";
        return body(PlatformErrorCode.DATA_CONFLICT, message, List.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> denied(AccessDeniedException ex) {
        return body(PlatformErrorCode.FORBIDDEN, "You do not have permission for this action", List.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> method(HttpRequestMethodNotSupportedException ex) {
        return body(PlatformErrorCode.METHOD_NOT_ALLOWED, "HTTP method " + ex.getMethod() + " is not supported here", List.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> noResource(NoResourceFoundException ex) {
        return body(PlatformErrorCode.NOT_FOUND, "No endpoint at this path", List.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ApiError> tooLarge(MaxUploadSizeExceededException ex) {
        return body(PlatformErrorCode.FILE_TOO_LARGE, "The file is too large", List.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return body(PlatformErrorCode.INTERNAL_ERROR, "Something went wrong. Quote the traceId when you report it.", List.of());
    }

    private static ResponseEntity<ApiError> body(ErrorCode code, String message, List<ApiError.FieldErrorItem> fields) {
        return ResponseEntity.status(code.httpStatus())
                .body(new ApiError(code.name(), message, fields, MDC.get(TraceIdFilter.MDC_KEY)));
    }

    private static String constraintName(Throwable ex) {
        Throwable t = ex;
        while (t != null) {
            if (t instanceof org.hibernate.exception.ConstraintViolationException cve) {
                return cve.getConstraintName();
            }
            t = t.getCause();
        }
        return null;
    }
}
