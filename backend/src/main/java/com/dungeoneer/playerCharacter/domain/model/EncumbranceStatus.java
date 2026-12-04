package com.dungeoneer.playerCharacter.domain.model;

/**
 * Encumbrance state derived from carried weight, effective Strength, size, and ruleset.
 */
public enum EncumbranceStatus {
    NORMAL,
    ENCUMBERED,
    HEAVILY_ENCUMBERED,
    OVER_CAPACITY
}
