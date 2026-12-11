package com.example.court.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;

@ControllerAdvice(annotations = RestController.class)
@Slf4j
public class GlobalExceptionHandler {
    @ExceptionHandler
    public ResponseEntity<AppError> catchEntityNotFoundException(EntityNotFoundException e) {
        log.error(e.getMessage(), e);
        return new ResponseEntity<>(new AppError(HttpStatus.NOT_FOUND.value(), e.getMessage()), HttpStatus.NOT_FOUND);
    }
    @ExceptionHandler({IllegalArgumentException.class, org.springframework.web.bind.MethodArgumentNotValidException.class,
        org.springframework.http.converter.HttpMessageNotReadableException.class,
        org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class})
    public ResponseEntity<AppError> invalid(Exception e) {
        String message = e instanceof IllegalArgumentException ? e.getMessage() : "Проверьте обязательные поля, длину значений и формат дат";
        return ResponseEntity.badRequest().body(new AppError(400, message));
    }
    @ExceptionHandler({EmailAlreadyExistsException.class, org.springframework.dao.DataIntegrityViolationException.class})
    public ResponseEntity<AppError> conflict(Exception e) {
        return ResponseEntity.status(409).body(new AppError(409, "Запись с таким уникальным значением уже существует или связана с другими данными"));
    }
    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    public ResponseEntity<AppError> unauthorized(Exception e) {
        return ResponseEntity.status(401).body(new AppError(401, "Неверный email или пароль"));
    }

}
