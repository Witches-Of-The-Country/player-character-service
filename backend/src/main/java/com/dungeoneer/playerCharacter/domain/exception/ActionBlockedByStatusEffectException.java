package com.dungeoneer.playerCharacter.domain.exception;

/**
 * Thrown when a character attempts an action while afflicted by a status effect with blocksActions = true.
 */
public class ActionBlockedByStatusEffectException extends RuntimeException {
    public ActionBlockedByStatusEffectException(String message) {
        super(message);
    }
}
