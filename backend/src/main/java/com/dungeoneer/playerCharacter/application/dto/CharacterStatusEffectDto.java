package com.dungeoneer.playerCharacter.application.dto;

import java.time.Instant;
import java.util.UUID;

public record CharacterStatusEffectDto(
        UUID id,
        UUID statusEffectId,
        String slug,
        String name,
        String nameEn,
        boolean skipsTurn,
        boolean blocksActions,
        boolean blocksReactions,
        boolean blocksMovement,
        boolean breaksConcentration,
        UUID sourceSpellId,
        String sourceName,
        Integer remainingRounds,
        Instant appliedAt
) {}
