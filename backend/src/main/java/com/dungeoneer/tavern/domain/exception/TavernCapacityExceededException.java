package com.dungeoneer.tavern.domain.exception;

public class TavernCapacityExceededException extends RuntimeException {
    public TavernCapacityExceededException(String message) {
        super(message);
    }
}
