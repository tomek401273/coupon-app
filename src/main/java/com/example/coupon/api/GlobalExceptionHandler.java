package com.example.coupon.api;

import com.example.coupon.domain.exception.CountryNotAllowedException;
import com.example.coupon.domain.exception.CouponAlreadyUsedException;
import com.example.coupon.domain.exception.CouponExhaustedException;
import com.example.coupon.domain.exception.CouponNotFoundException;
import com.example.coupon.domain.exception.DuplicateCouponCodeException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  @ExceptionHandler(CouponNotFoundException.class)
  ProblemDetail handleNotFound(CouponNotFoundException ex) {
    return problem(HttpStatus.NOT_FOUND, "Coupon not found", ex.getMessage(), "COUPON_NOT_FOUND");
  }

  @ExceptionHandler(CountryNotAllowedException.class)
  ProblemDetail handleCountryNotAllowed(CountryNotAllowedException ex) {
    return problem(
        HttpStatus.FORBIDDEN, "Country not allowed", ex.getMessage(), "COUNTRY_NOT_ALLOWED");
  }

  @ExceptionHandler(CouponExhaustedException.class)
  ProblemDetail handleExhausted(CouponExhaustedException ex) {
    return problem(HttpStatus.CONFLICT, "Coupon exhausted", ex.getMessage(), "COUPON_EXHAUSTED");
  }

  @ExceptionHandler(CouponAlreadyUsedException.class)
  ProblemDetail handleAlreadyUsed(CouponAlreadyUsedException ex) {
    return problem(
        HttpStatus.CONFLICT, "Coupon already used", ex.getMessage(), "COUPON_ALREADY_USED");
  }

  @ExceptionHandler(DuplicateCouponCodeException.class)
  ProblemDetail handleDuplicate(DuplicateCouponCodeException ex) {
    return problem(HttpStatus.CONFLICT, "Duplicate coupon code", ex.getMessage(), "DUPLICATE_CODE");
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    ProblemDetail body =
        problem(
            HttpStatus.BAD_REQUEST,
            "Validation failed",
            "One or more fields are invalid",
            "VALIDATION_FAILED");
    List<String> errors =
        ex.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + " " + error.getDefaultMessage())
            .toList();
    body.setProperty("errors", errors);
    return ResponseEntity.badRequest().body(body);
  }

  private static ProblemDetail problem(
      HttpStatus status, String title, String detail, String code) {
    ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, detail);
    problemDetail.setTitle(title);
    problemDetail.setProperty("code", code);
    return problemDetail;
  }
}
