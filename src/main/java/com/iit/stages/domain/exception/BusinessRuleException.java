package com.iit.stages.domain.exception;

/** Regle metier violee. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) { super(message); }
}
