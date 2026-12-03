package com.dungeoneer.playerCharacter.application.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request DTO for linking a status effect to a spell.
 */
public record SpellStatusEffectRequest(
        @NotNull(message = "Status effect id is required")
        UUID statusEffectId,

        String triggerType,
        String saveAbility,

        @Min(value = 1, message = "Duration rounds must be at least 1")
        Integer durationRounds,

        Boolean repeatSaveEndOfTurn,
        String targetType
) {
    public SpellStatusEffectRequest(
            UUID statusEffectId,
            String triggerType,
            String saveAbility,
            Integer durationRounds,
            Boolean repeatSaveEndOfTurn
    ) {
        this(statusEffectId, triggerType, saveAbility, durationRounds, repeatSaveEndOfTurn, "TARGET");
    }

    public String resolvedTriggerType() {
        return (triggerType != null && !triggerType.isBlank()) ? triggerType.trim().toUpperCase() : "ON_FAILED_SAVE";
    }

    public String resolvedSaveAbility() {
        return (saveAbility != null && !saveAbility.isBlank()) ? saveAbility.trim().toUpperCase() : null;
    }

    public boolean resolvedRepeatSaveEndOfTurn() {
        return Boolean.TRUE.equals(repeatSaveEndOfTurn);
    }

    public String resolvedTargetType() {
        return "SELF".equalsIgnoreCase(targetType != null ? targetType.trim() : "") ? "SELF" : "TARGET";
    }
}
