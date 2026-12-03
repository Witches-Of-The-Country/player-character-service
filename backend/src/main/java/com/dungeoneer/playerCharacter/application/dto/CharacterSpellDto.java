package com.dungeoneer.playerCharacter.application.dto;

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
        String notes
) {}
