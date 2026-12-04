package com.dungeoneer.tavern.domain.exception;

public class TavernNotFoundException extends RuntimeException {
    public TavernNotFoundException(String message) {
        super(message);
    }
}
