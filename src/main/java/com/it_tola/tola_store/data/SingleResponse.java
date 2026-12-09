package com.it_tola.tola_store.data;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SingleResponse<T> {
    private Boolean success;
    private int status;
    private String message;
    private T data;
    private LocalDate timeStamp;

    public static <T> SingleResponse<T> success(boolean success, String message, HttpStatus status, T data) {
        return SingleResponse
                .<T>builder()
                .success(success)
                .status(status != null ? status.value() : HttpStatus.OK.value())
                .message(message)
                .data(data)
                .timeStamp(LocalDate.now())
                .build();
    }

    public static <T> SingleResponse<T> success(String message, T data) {
        return SingleResponse
                .<T>builder()
                .success(true)
                .status(HttpStatus.OK.value())
                .message(message)
                .data(data)
                .timeStamp(LocalDate.now())
                .build();
    }

    public static <T> SingleResponse<T> error(String message, int status) {
        return SingleResponse
                .<T>builder()
                .success(false)
                .status(status)
                .message(message)
                .data(null)
                .timeStamp(LocalDate.now())
                .build();
    }
}
