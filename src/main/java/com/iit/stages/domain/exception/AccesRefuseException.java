package com.iit.stages.domain.exception;

/** Action interdite pour cet acteur. */
public class AccesRefuseException extends RuntimeException {
    public AccesRefuseException(String message) { super(message); }
}
