package com.test;

import com.test.exceptions.BadRequestException;
import com.test.exceptions.IntervalServerErrorException;
import com.test.exceptions.NotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ValidationException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import org.hibernate.InstantiationException;
import org.hibernate.LazyInitializationException;
import org.hibernate.NonUniqueResultException;
import org.hibernate.PropertyValueException;
import org.hibernate.query.sqm.PathElementException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException.TooManyRequests;
import org.springframework.web.context.request.WebRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(TooManyRequests.class)
  @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
  public final ProblemDetail tooManyRequests(Exception ex, WebRequest req) {
    log.error("Handle Too Many Requests - Exception: {} , WebRequest: {}", ex, req);
    return ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
  }

  @ExceptionHandler({BadRequestException.class, HttpMessageNotReadableException.class,
      PropertyValueException.class, ValidationException.class})
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public final ProblemDetail handleExceptions(Exception ex, WebRequest req) {
    log.error("Handle Bad Request - Exception: {} , WebRequest: {}", ex, req);
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
  }

  @ExceptionHandler({NotFoundException.class})
  @ResponseStatus(HttpStatus.NOT_FOUND)
  public final ProblemDetail notFound(Exception ex, WebRequest req) {
    log.error("Handle Not Found - Exception: {} , WebRequest: {}", ex, req);
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
  }

  @ExceptionHandler({NullPointerException.class,
      LazyInitializationException.class, TimeoutException.class, PathElementException.class,
      NoSuchElementException.class, NonUniqueResultException.class, InstantiationException.class,
      RuntimeException.class, IntervalServerErrorException.class})
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  public final ProblemDetail handleInternalServerError(Exception ex, WebRequest req) {
    log.error("Handle INTERNAL SERVER ERROR - Exception: {} , WebRequest: {}", ex, req);
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.INTERNAL_SERVER_ERROR, "Something Went Wrong. Please Try Again Later"
    );
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  protected ProblemDetail handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex) {
    log.error("handleMethodArgumentNotValid - MethodArgumentNotValidException: {}",
        ex.getMessage());

    List<String> errors = new ArrayList<>();
    ex.getBindingResult().getAllErrors().forEach(error -> {
      String fieldName = ((FieldError) error).getField();
      String message = error.getDefaultMessage();
      errors.add("Field Name: " + fieldName + " Message: " + message);
    });

    log.error("MethodArgumentNotValidException: {}", errors);
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, errors.toString());
  }

  @ExceptionHandler({
      ObjectOptimisticLockingFailureException.class,
      OptimisticLockingFailureException.class
  })
  @ResponseBody
  public ProblemDetail handleConflict(Exception ex, WebRequest req) {
    log.error("handleConflict - Exception: {} , WebRequest: {}", ex, req);
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.CONFLICT,
        "Row was updated or deleted by another user. Please refresh the page and try again"
    );
  }

  @ExceptionHandler(ConstraintViolationException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  @ResponseBody
  public ProblemDetail handleConstraintViolationException(
      final ConstraintViolationException constraintViolationException) {
    Set<ConstraintViolation<?>> constraintViolations = constraintViolationException.getConstraintViolations();

    String message = constraintViolations.stream()
        .map(constraintViolation -> String.format(
                "%s value '%s' %s",
                constraintViolation.getPropertyPath(),
                constraintViolation.getInvalidValue(), constraintViolation.getMessage()
            )
        )
        .collect(Collectors.joining(", "));

    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message);
  }

  @ExceptionHandler({SQLException.class, DataIntegrityViolationException.class})
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  @ResponseBody
  public ProblemDetail handelSqlExceptions(final SQLException sqlException) {
    log.error("Something went wrong in database with cause: {}", sqlException.getMessage());
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.BAD_REQUEST, "Something went wrong in database"
    );
  }

  @ExceptionHandler({HttpRequestMethodNotSupportedException.class})
  @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
  public final ProblemDetail methodNotAllowed(Exception ex, WebRequest req) {
    log.error("Handle METHOD NOT ALLOWED - Exception: {} , WebRequest: {}", ex, req);
    return ProblemDetail.forStatusAndDetail(HttpStatus.METHOD_NOT_ALLOWED, ex.getMessage());
  }

}
