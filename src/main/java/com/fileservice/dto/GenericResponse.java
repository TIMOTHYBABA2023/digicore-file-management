package com.fileservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.springframework.http.HttpStatus;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class GenericResponse {
    private boolean isSuccess;
    private String message;
    private HttpStatus httpStatus;
    private Object data;

    public GenericResponse(boolean isSuccess, String message, HttpStatus httpStatus) {
        this.isSuccess = isSuccess;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public GenericResponse(boolean isSuccess, HttpStatus httpStatus) {
        this.isSuccess = isSuccess;
        this.httpStatus = httpStatus;
    }

    public GenericResponse(Object data, HttpStatus httpStatus) {
        this.data = data;
        this.httpStatus = httpStatus;
    }

    public GenericResponse(HttpStatus httpStatus) {
        this.httpStatus = httpStatus;
    }

    public GenericResponse(String message, HttpStatus httpStatus) {
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public GenericResponse(String message, HttpStatus httpStatus, Object data) {
        this.message = message;
        this.httpStatus = httpStatus;
        this.data = data;
    }

}