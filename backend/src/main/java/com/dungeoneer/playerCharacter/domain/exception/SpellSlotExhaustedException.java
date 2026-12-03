package com.dungeoneer.playerCharacter.domain.exception;

/**
 * Thrown when a character attempts to cast a spell without available spell slots or free casts.
 */
public class SpellSlotExhaustedException extends RuntimeException {
    public SpellSlotExhaustedException(String message) {
        super(message);
    }
}
