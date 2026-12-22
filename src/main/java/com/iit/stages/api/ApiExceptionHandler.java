package com.iit.stages.api;

import com.iit.stages.domain.exception.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Traduit les exceptions en reponses "problem detail" avec le bon code HTTP. */
@RestControllerAdvice(basePackages = "com.iit.stages.api")
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    ProblemDetail introuvable(NotFoundException e) { return probleme(HttpStatus.NOT_FOUND, e.getMessage()); }

    @ExceptionHandler(AccesRefuseException.class)
    ProblemDetail interdit(AccesRefuseException e) { return probleme(HttpStatus.FORBIDDEN, e.getMessage()); }

    @ExceptionHandler(BusinessRuleException.class)
    ProblemDetail regle(BusinessRuleException e) { return probleme(HttpStatus.CONFLICT, e.getMessage()); }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail integrite(DataIntegrityViolationException e) {
        return probleme(HttpStatus.CONFLICT, "Donnée en conflit avec la base");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .collect(java.util.stream.Collectors.joining(", "));
        return ResponseEntity.badRequest().body(probleme(HttpStatus.BAD_REQUEST, detail));
    }

    private ProblemDetail probleme(HttpStatus status, String detail) {
        return ProblemDetail.forStatusAndDetail(status, detail);
    }
}
