package org.example.synctogetherback.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ApiExceptionHandler {
    @ExceptionHandler({ IllegalArgumentException.class, java.time.format.DateTimeParseException.class })
    public ResponseEntity<?> badReq(Exception e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }
}
