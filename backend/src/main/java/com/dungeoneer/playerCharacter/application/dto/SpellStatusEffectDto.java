package com.dungeoneer.playerCharacter.application.dto;

import java.util.UUID;

/**
 * Hydrated status effect attachment returned on SpellDto.
 */
public record SpellStatusEffectDto(
        UUID id,
        UUID statusEffectId,
        String slug,
        String name,
        String nameEn,
        String description,
        String triggerType,
        String saveAbility,
        Integer durationRounds,
        boolean repeatSaveEndOfTurn,
        String targetType
) {
    public SpellStatusEffectDto(
            UUID id,
            UUID statusEffectId,
            String slug,
            String name,
            String nameEn,
            String description,
            String triggerType,
            String saveAbility,
            Integer durationRounds,
            boolean repeatSaveEndOfTurn
    ) {
        this(id, statusEffectId, slug, name, nameEn, description, triggerType, saveAbility, durationRounds, repeatSaveEndOfTurn, "TARGET");
    }
}
