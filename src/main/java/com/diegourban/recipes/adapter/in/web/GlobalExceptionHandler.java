package com.diegourban.recipes.adapter.in.web;

import com.diegourban.recipes.adapter.in.web.model.FieldErrorDto;
import com.diegourban.recipes.application.DuplicateRecipeNameException;
import com.diegourban.recipes.application.InvalidSearchRequestException;
import com.diegourban.recipes.application.RecipeNotFoundException;
import com.diegourban.recipes.application.StaleRecipeException;
import com.diegourban.recipes.domain.InvalidRecipeException;
import com.diegourban.recipes.domain.Violation;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Renders every error as RFC 9457 Problem Details. Spring MVC exceptions are handled by the base
 * class. Validation is done by the domain alone, so every invalid field is reported together in an
 * {@code errors} extension. Anything unexpected is logged and answered with a generic 500.
 *
 * <p>The catch-all also takes precedence over {@code @ResponseStatus} on exception classes, so an
 * exception that needs its own status gets its own handler here.
 */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  /** The cause is logged for operators; the client learns nothing about it. */
  @ExceptionHandler
  ProblemDetail handleUnexpected(Exception exception) {
    LOG.error("Unexpected error while handling a request", exception);
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
  }

  @ExceptionHandler
  ProblemDetail handleNotFound(RecipeNotFoundException exception) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
  }

  @ExceptionHandler
  ProblemDetail handleDuplicateName(DuplicateRecipeNameException exception) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
  }

  @ExceptionHandler
  ProblemDetail handleStale(StaleRecipeException exception) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.PRECONDITION_FAILED, exception.getMessage());
  }

  @ExceptionHandler
  ProblemDetail handleInvalidRecipe(InvalidRecipeException exception) {
    return validationProblem(
        "The recipe breaks one or more validation rules.", exception.violations());
  }

  @ExceptionHandler
  ProblemDetail handleInvalidSearchRequest(InvalidSearchRequestException exception) {
    return validationProblem(
        "The search or paging parameters are out of range.", exception.violations());
  }

  /** A parameter that can't be converted, such as {@code servings=abc}, names itself in errors. */
  @Override
  protected ResponseEntity<Object> handleTypeMismatch(
      TypeMismatchException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    var field =
        exception instanceof MethodArgumentTypeMismatchException mismatch
            ? mismatch.getName()
            : exception.getPropertyName();
    var violation = new Violation(field, expectation(exception.getRequiredType()));
    return ResponseEntity.badRequest()
        .body(validationProblem("A parameter has the wrong type.", List.of(violation)));
  }

  /**
   * A body that is valid JSON but has a value of the wrong type, such as {@code "servings":
   * "four"}, names the field in errors. JSON that can't be parsed at all keeps the generic 400.
   */
  @Override
  protected ResponseEntity<Object> handleHttpMessageNotReadable(
      HttpMessageNotReadableException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
      if (cause instanceof MismatchedInputException mismatch && !mismatch.getPath().isEmpty()) {
        var violation =
            new Violation(fieldPath(mismatch.getPath()), expectation(mismatch.getTargetType()));
        return ResponseEntity.badRequest()
            .body(validationProblem("A field has the wrong type.", List.of(violation)));
      }
    }
    return super.handleHttpMessageNotReadable(exception, headers, status, request);
  }

  /** {@code ingredients[1].name}, in the same notation the domain uses for its violations. */
  private static String fieldPath(List<JacksonException.Reference> path) {
    var field = new StringBuilder();
    for (var reference : path) {
      if (reference.getPropertyName() != null) {
        if (!field.isEmpty()) {
          field.append('.');
        }
        field.append(reference.getPropertyName());
      } else if (reference.getIndex() >= 0) {
        field.append('[').append(reference.getIndex()).append(']');
      }
    }
    return field.toString();
  }

  private static String expectation(Class<?> requiredType) {
    if (Boolean.class.equals(requiredType) || boolean.class.equals(requiredType)) {
      return "must be true or false";
    }
    if (Integer.class.equals(requiredType) || int.class.equals(requiredType)) {
      return "must be a whole number";
    }
    if (UUID.class.equals(requiredType)) {
      return "must be a UUID";
    }
    return "has the wrong type";
  }

  private static ProblemDetail validationProblem(String detail, List<Violation> violations) {
    var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
    problem.setProperty(
        "errors", violations.stream().map(v -> new FieldErrorDto(v.field(), v.message())).toList());
    return problem;
  }
}
