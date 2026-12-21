package com.example.devil.room.controller;

import com.example.devil.room.exception.RoomExceptions;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = RoomController.class)
public class RoomExceptionHandler {

    public record ErrorResponse(String message) {
    }

    @ExceptionHandler(RoomExceptions.NotFound.class)
    public ResponseEntity<ErrorResponse> notFound(
            RoomExceptions.NotFound e
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(e.getMessage()));
    }

    @ExceptionHandler(RoomExceptions.Forbidden.class)
    public ResponseEntity<ErrorResponse> forbidden(
            RoomExceptions.Forbidden e
    ) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse(e.getMessage()));
    }

    @ExceptionHandler(RoomExceptions.Conflict.class)
    public ResponseEntity<ErrorResponse> conflict(
            RoomExceptions.Conflict e
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> badRequest(
            IllegalArgumentException e
    ) {
        return ResponseEntity.badRequest()
                .body(new ErrorResponse(e.getMessage()));
    }
}