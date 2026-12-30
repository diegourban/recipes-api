package com.diegourban.recipes.adapter.in.web;

import com.diegourban.recipes.adapter.in.web.model.FieldErrorDto;
import com.diegourban.recipes.application.DuplicateRecipeNameException;
import com.diegourban.recipes.application.RecipeNotFoundException;
import com.diegourban.recipes.application.StaleRecipeException;
import com.diegourban.recipes.domain.InvalidRecipeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Renders every error as RFC 9457 Problem Details. Spring MVC exceptions are handled by the base
 * class. Validation is done by the domain alone, so every invalid field is reported together in an
 * {@code errors} extension.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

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
    var problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, "The recipe breaks one or more validation rules.");
    problem.setProperty(
        "errors",
        exception.violations().stream()
            .map(v -> new FieldErrorDto(v.field(), v.message()))
            .toList());
    return problem;
  }
}
