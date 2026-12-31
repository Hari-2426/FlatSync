package com.flatsync.integration.fileupload.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class FileUploadException extends RuntimeException {

    private final String code;
    private final HttpStatus status;

    public FileUploadException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }
}
