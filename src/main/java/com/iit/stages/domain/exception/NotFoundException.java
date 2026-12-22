package com.iit.stages.domain.exception;

/** Ressource introuvable. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) { super(message); }
}
