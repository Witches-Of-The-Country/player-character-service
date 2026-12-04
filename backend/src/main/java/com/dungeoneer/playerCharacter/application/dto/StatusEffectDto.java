package com.dungeoneer.playerCharacter.application.dto;

import java.util.Map;
import java.util.UUID;

public record StatusEffectDto(
        UUID id,
        String ruleset,
        String slug,
        String nameEn,
        String name,
        String description,
        boolean skipsTurn,
        boolean blocksActions,
        boolean blocksReactions,
        boolean blocksMovement,
        boolean breaksConcentration,
        Map<String, Object> modifiers,
        String source,
        UUID ownerId
) {}
