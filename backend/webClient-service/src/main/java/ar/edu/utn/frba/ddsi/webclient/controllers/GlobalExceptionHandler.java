package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log =
          LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(BadRequestException.class)
  public String handleBadRequest(
          BadRequestException ex,
          HttpServletResponse response
  ) {
    log.error("Bad request: {}", ex.getMessage(), ex);
    response.setStatus(HttpStatus.BAD_REQUEST.value());
    return "error/400";
  }

  @ExceptionHandler(ResourceNotFoundException.class)
  public String handleNotFound(
          ResourceNotFoundException ex,
          HttpServletResponse response
  ) {
    log.warn("Resource not found: {}", ex.getMessage());
    response.setStatus(HttpStatus.NOT_FOUND.value());
    return "error/404";
  }

  @ExceptionHandler(ServerDownException.class)
  public String serverError(
          ServerDownException ex,
          HttpServletResponse response
  ) {
    log.error("Server error: {}", ex.getMessage(), ex);
    response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
    return "error/500";
  }
}
