package com.dungeoneer.tavern.domain.exception;

public class TavernAccessDeniedException extends RuntimeException {
    public TavernAccessDeniedException(String message) {
        super(message);
    }
}
