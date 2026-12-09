package com.it_tola.tola_store.exception;

import com.it_tola.tola_store.data.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalException {

    // 400 - Invalid JSON
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse<Void>> handleInvalidJson(HttpMessageNotReadableException ex) {
        String message = "Invalid request body.";
        if (ex.getMessage() != null && ex.getMessage().contains("UUID")) {
            message = "Invalid UUID format. Please provide a valid UUID.";
        }
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.error(
                        HttpStatus.BAD_REQUEST,
                        message
                ));
    }

    // 400 - Validation
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse<Map<String, String>>> handleValidation(MethodArgumentNotValidException ex) {

        Map<String, String> fieldErrors =
                ex.getBindingResult()
                        .getFieldErrors()
                        .stream()
                        .collect(Collectors.toMap(
                                FieldError::getField,
                                fe -> fe.getDefaultMessage() != null
                                        ? fe.getDefaultMessage()
                                        : "Invalid value",
                                (existing, _) -> existing
                        ));

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.error(
                        HttpStatus.BAD_REQUEST,
                        "Validation failed",
                        fieldErrors
                ));
    }

    // 400 - ConstraintViolationException
    @ExceptionHandler(jakarta.validation.ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse<Map<String, String>>> handleConstraintViolation(jakarta.validation.ConstraintViolationException ex) {
        Map<String, String> fieldErrors = ex.getConstraintViolations().stream()
                .collect(Collectors.toMap(
                        v -> v.getPropertyPath().toString(),
                        v -> v.getMessage() != null ? v.getMessage() : "Invalid value",
                        (existing, _) -> existing
                ));
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.error(
                        HttpStatus.BAD_REQUEST,
                        "Validation failed",
                        fieldErrors
                ));
    }

    // 400 - Invalid PathVariable / RequestParam type
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn(
                "Parameter type mismatch: parameter={}, value={}, requiredType={}",
                ex.getName(),
                ex.getValue(),
                ex.getRequiredType()
        );
        String message;
        if ("userId".equals(ex.getName()) && ex.getRequiredType() == UUID.class) {
            message = "Invalid userId. Please provide a valid UUID.";
        } else if (ex.getRequiredType() == UUID.class) {
            message = "Invalid " + ex.getName() + ". Please provide a valid UUID.";
        } else {
            message = "Invalid value for parameter: " + ex.getName();
        }
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.error(
                        HttpStatus.BAD_REQUEST,
                        message
                ));
    }

    // Custom application exceptions
    @ExceptionHandler(BaseException.class)
    public ResponseEntity<ErrorResponse<Void>> handleBaseException(BaseException ex) {
        log.warn(
                "Handled [{}]: {}",
                ex.getClass().getSimpleName(),
                ex.getMessage()
        );
        return ResponseEntity
                .status(ex.getStatus())
                .body(ErrorResponse.error(
                        ex.getStatus(),
                        ex.getMessage()
                ));
    }

    // 401 - Bad credentials
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ErrorResponse.error(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid phone number or password."
                ));
    }

    // 403 - Disabled
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ErrorResponse<Void>> handleDisabled(DisabledException ex) {
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.error(
                        HttpStatus.FORBIDDEN,
                        ex.getMessage()
                ));
    }

    // 409 - Database constraint
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse<Void>> handleDataIntegrity(DataIntegrityViolationException ex) {
        String root = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage();
        log.error("Data integrity violation: {}", root, ex);

        String message = parseDataIntegrityMessage(root);
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErrorResponse.error(HttpStatus.CONFLICT, message));
    }

    private String parseDataIntegrityMessage(String root) {
        if (root == null || root.isBlank()) {
            return "Data integrity violation.";
        }

        String lower = root.toLowerCase();

        // 1. Specific known constraints
        if (lower.contains("uq_product_supplier")) {
            return "This product already exists for the given supplier.";
        }
        if (lower.contains("tbl_products_product_name_key")) {
            return "A product with this name already exists.";
        }
        if (lower.contains("tbl_brands_brand_slug_key")) {
            return "A brand with this slug already exists.";
        }
        if (lower.contains("tbl_brands_brand_name_key")) {
            return "A brand with this name already exists.";
        }
        if (lower.contains("tbl_categories_slug") || lower.contains("idx_category_slug")) {
            return "A category with this slug already exists.";
        }
        if (lower.contains("tbl_users_email_key")) {
            return "This email address is already registered.";
        }
        if (lower.contains("tbl_users_phone_number_key")) {
            return "This phone number is already registered.";
        }
        if (lower.contains("tbl_product_code_barcode_key")) {
            return "This barcode already exists.";
        }

        // 2. Extract duplicate key details (e.g. Key (product_name)=(Serum) already exists)
        Matcher dupMatcher = Pattern.compile("Key \\((.*?)\\)=\\((.*?)\\) already exists", Pattern.CASE_INSENSITIVE).matcher(root);
        if (dupMatcher.find()) {
            String field = dupMatcher.group(1);
            String value = dupMatcher.group(2);
            return "Duplicate entry: " + field + " '" + value + "' already exists.";
        }

        // 3. Extract null value in column (e.g. null value in column "brand_slug" of relation "tbl_brands" violates not-null constraint)
        Matcher nullMatcher = Pattern.compile("null value in column \"(.*?)\"", Pattern.CASE_INSENSITIVE).matcher(root);
        if (nullMatcher.find()) {
            String column = nullMatcher.group(1);
            return "Field '" + column + "' is required and cannot be null.";
        }

        // 4. Value too long for column (e.g. value too long for type character varying(50))
        Matcher lengthMatcher = Pattern.compile("value too long for type character varying\\((\\d+)\\)", Pattern.CASE_INSENSITIVE).matcher(root);
        if (lengthMatcher.find()) {
            String maxLen = lengthMatcher.group(1);
            return "Input value is too long (maximum length allowed is " + maxLen + " characters).";
        }

        // 5. Foreign key constraint
        Matcher fkMatcher = Pattern.compile("Key \\((.*?)\\)=\\((.*?)\\) is not present in table \"(.*?)\"", Pattern.CASE_INSENSITIVE).matcher(root);
        if (fkMatcher.find()) {
            String field = fkMatcher.group(1);
            String value = fkMatcher.group(2);
            String table = fkMatcher.group(3);
            return "Referenced record not found: " + field + " '" + value + "' does not exist in " + table + ".";
        }

        if (lower.contains("foreign key")) {
            return "This record references, or is referenced by, another record that cannot be linked.";
        }
        if (lower.contains("duplicate") || lower.contains("unique")) {
            return "Duplicate entry — this record already exists.";
        }
        if (lower.contains("null")) {
            return "A required field is missing.";
        }

        // 6. Clean up raw PostgreSQL error message
        String clean = root.replace("ERROR: ", "").trim();
        int newlineIndex = clean.indexOf('\n');
        if (newlineIndex > 0) {
            clean = clean.substring(0, newlineIndex).trim();
        }
        return "Data integrity violation: " + clean;
    }

    // 504 - Async timeout
    @ExceptionHandler(AsyncRequestTimeoutException.class)
    public ResponseEntity<ErrorResponse<Void>> handleAsyncTimeout(AsyncRequestTimeoutException ex) {
        log.warn("Async request timed out", ex);
        return ResponseEntity
                .status(HttpStatus.GATEWAY_TIMEOUT)
                .body(ErrorResponse.error(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "Request took too long. Please try again."
                ));
    }

    // ResponseStatusException
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse<Void>> handleResponseStatus(ResponseStatusException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        String message = ex.getReason() != null
                ? ex.getReason()
                : status.getReasonPhrase();
        return ResponseEntity
                .status(status)
                .body(ErrorResponse.error(
                        status,
                        message
                ));
    }

    // 400 - Illegal argument
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        log.warn("Illegal argument: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.error(
                        HttpStatus.BAD_REQUEST,
                        ex.getMessage()
                ));
    }

    // 409 - Illegal state
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse<Void>> handleIllegalState(IllegalStateException ex) {
        log.warn("Illegal state: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ErrorResponse.error(
                        HttpStatus.CONFLICT,
                        ex.getMessage()
                ));
    }

    // 500 - Unexpected error
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse<Void>> handleGeneric(Exception ex) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.error(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        ex.getClass().getSimpleName() + ": " + ex.getMessage()
                ));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse<Void>> handleDataAccess(DataAccessException ex) {
        log.error("Database error", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.error(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "A database error occurred. Please try again later."
                ));
    }
}