package com.cateringbox.exception;

import com.cateringbox.dto.ApiErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
  @ExceptionHandler(ArithmeticException.class)
  public ResponseEntity<ApiErrorResponse> handleAmountOverflow(ArithmeticException ex) {
    return ResponseEntity.badRequest().body(new ApiErrorResponse("Amount exceeds supported range"));
  }
  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ApiErrorResponse> handleApiException(ApiException ex) {
    return ResponseEntity.status(ex.getStatus()).body(new ApiErrorResponse(ex.getMessage()));
  }

  @ExceptionHandler(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ApiErrorResponse> handleTypeMismatch(Exception ex) {
    return ResponseEntity.badRequest().body(new ApiErrorResponse("Invalid parameter type"));
  }

  @ExceptionHandler({org.springframework.dao.PessimisticLockingFailureException.class, org.springframework.dao.CannotAcquireLockException.class})
  public ResponseEntity<ApiErrorResponse> handleConflict(Exception ex) {
    return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiErrorResponse("Concurrent update; please retry"));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ApiErrorResponse> handleMalformedJson(HttpMessageNotReadableException ex) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiErrorResponse("Invalid JSON payload"));
  }
}
