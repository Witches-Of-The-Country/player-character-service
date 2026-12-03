package com.dungeoneer.playerCharacter.application.dto;

import java.util.List;
import java.util.UUID;

public record CombatStateDto(
        boolean canAct,
        boolean canMove,
        boolean canReact,
        boolean shouldSkipTurn,
        UUID concentratingSpellId,
        List<CharacterStatusEffectDto> activeStatusEffects
) {}
