package com.dungeoneer.playerCharacter.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record CreateHomebrewStatusEffectRequest(
        @NotBlank(message = "Ruleset is required")
        String ruleset,

        @NotBlank(message = "Name is required")
        @Size(max = 120)
        String name,

        @Size(max = 120)
        String nameEn,

        @NotBlank(message = "Description is required")
        String description,

        boolean skipsTurn,
        boolean blocksActions,
        boolean blocksReactions,
        boolean blocksMovement,
        boolean breaksConcentration,
        Map<String, Object> modifiers
) {}
