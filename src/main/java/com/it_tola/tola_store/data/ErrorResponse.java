package com.it_tola.tola_store.data;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse<T> {
    private Boolean success;
    private int status;
    private String message;
    private T error;
    private LocalDateTime timestamp;

    public static <T> ErrorResponse<T> error(HttpStatus status, String message, T error) {
        return ErrorResponse.<T>builder()
                .success(false)
                .status(status.value())
                .message(message)
                .error(error)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ErrorResponse<T> error(HttpStatus status, String message) {
        return ErrorResponse.<T>builder()
                .success(false)
                .status(status.value())
                .message(message)
                .error(null)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ErrorResponse<T> error(String message) {
        return ErrorResponse.<T>builder()
                .success(false)
                .status(HttpStatus.BAD_REQUEST.value())
                .message(message)
                .error(null)
                .timestamp(LocalDateTime.now())
                .build();
    }
}