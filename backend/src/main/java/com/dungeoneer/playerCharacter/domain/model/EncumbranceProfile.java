package com.dungeoneer.playerCharacter.domain.model;

/**
 * Value object holding a character's carried weight, carrying capacity thresholds (in kg),
 * current encumbrance status, and movement speed penalty (in feet).
 */
public record EncumbranceProfile(
        double carriedWeightKg,
        double carryingCapacityKg,
        Double encumberedThresholdKg,
        Double heavilyEncumberedThresholdKg,
        EncumbranceStatus status,
        int speedPenaltyFeet
) {
}
