package com.dungeoneer.playerCharacter.application.dto;

import com.dungeoneer.playerCharacter.domain.model.SpellMechanics;

import java.util.List;
import java.util.UUID;

public record CharacterSpellDto(
        UUID id,
        UUID spellId,
        String name,
        String nameEn,
        int level,
        String school,
        String castingTime,
        String rangeArea,
        String components,
        String duration,
        String description,
        String sourceType,
        UUID sourceId,
        String castingMode,
        String spellcastingAbility,
        boolean isPrepared,
        Integer freeCastsMax,
        Integer freeCastsRemaining,
        String resetOn,
        String notes,
        String ruleset,
        String source,
        SpellMechanics mechanicalProperties,
        List<SpellStatusEffectDto> statusEffects
) {
    public CharacterSpellDto {
        mechanicalProperties = mechanicalProperties != null ? mechanicalProperties : SpellMechanics.empty();
        statusEffects = statusEffects != null ? List.copyOf(statusEffects) : List.of();
    }

    public CharacterSpellDto(
            UUID id,
            UUID spellId,
            String name,
            String nameEn,
            int level,
            String school,
            String castingTime,
            String rangeArea,
            String components,
            String duration,
            String description,
            String sourceType,
            UUID sourceId,
            String castingMode,
            String spellcastingAbility,
            boolean isPrepared,
            Integer freeCastsMax,
            Integer freeCastsRemaining,
            String resetOn,
            String notes
    ) {
        this(id, spellId, name, nameEn, level, school, castingTime, rangeArea, components, duration, description,
                sourceType, sourceId, castingMode, spellcastingAbility, isPrepared, freeCastsMax, freeCastsRemaining,
                resetOn, notes, null, null, SpellMechanics.empty(), List.of());
    }
}
