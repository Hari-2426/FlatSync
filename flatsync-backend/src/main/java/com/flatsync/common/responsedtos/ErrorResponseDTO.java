package com.flatsync.common.responsedtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponseDTO {

    private boolean success;
    private String code;
    private String message;
    private Map<String, String> errors;
    private Instant timestamp;

    public static ErrorResponseDTO of(String code, String message) {
        return ErrorResponseDTO.builder()
                .success(false)
                .code(code)
                .message(message)
                .timestamp(Instant.now())
                .build();
    }

    public static ErrorResponseDTO of(String code, String message, Map<String, String> errors) {
        return ErrorResponseDTO.builder()
                .success(false)
                .code(code)
                .message(message)
                .errors(errors)
                .timestamp(Instant.now())
                .build();
    }
}
