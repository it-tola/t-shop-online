package com.it_tola.tola_store.data;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MultipleResponse<T> {
    private Boolean success;
    private int status;
    private String message;
    private List<T> content;
    private int number;
    private int size;
    private int totalPage;
    private Long totalElements;
    private Boolean hasNext;
    private Boolean hasPrevious;
    private LocalDate timeStamp;

    public static <T> MultipleResponse <T> success(HttpStatus status, String message, Page<T> data) {
        return MultipleResponse
                .<T>builder()
                .success(true)
                .status(status.value())
                .message(message)
                .content(data.getContent())
                .number(data.getNumber())
                .size(data.getSize())
                .totalPage(data.getTotalPages())
                .totalElements(data.getTotalElements())
                .hasNext(data.hasNext())
                .hasPrevious(data.hasPrevious())
                .timeStamp(LocalDate.now())
                .build();
    }

    public static <T> MultipleResponse<T> success(String message , Page<T> data) {
        return MultipleResponse
                .<T>builder()
                .success(true)
                .status(HttpStatus.OK.value())
                .message(message)
                .content(data.getContent())
                .number(data.getNumber())
                .size(data.getSize())
                .totalPage(data.getTotalPages())
                .totalElements(data.getTotalElements())
                .hasNext(data.hasNext())
                .hasPrevious(data.hasPrevious())
                .timeStamp(LocalDate.now())
                .build();
    }
}
