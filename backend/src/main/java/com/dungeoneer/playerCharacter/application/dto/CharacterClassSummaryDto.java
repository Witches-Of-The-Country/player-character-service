package com.dungeoneer.playerCharacter.application.dto;

import java.util.UUID;

public record CharacterClassSummaryDto(
        UUID classProgressionId,
        UUID archetypeId,
        UUID subclassId,
        String className,
        String subclassName,
        int classLevel,
        String hitDie,
        int hitDiceSpent,
        int availableHitDice,
        String spellcastingType,
        String spellcastingAbility,
        String spellPreparationType
) {
    public CharacterClassSummaryDto(String className, String subclassName, int classLevel) {
        this(null, null, null, className, subclassName, classLevel, null, 0, classLevel, "NONE", null, "NONE");
    }

    public CharacterClassSummaryDto(
            String className,
            String subclassName,
            int classLevel,
            String hitDie,
            int hitDiceSpent,
            int availableHitDice
    ) {
        this(null, null, null, className, subclassName, classLevel, hitDie, hitDiceSpent, availableHitDice, "NONE", null, "NONE");
    }

    public CharacterClassSummaryDto(
            UUID classProgressionId,
            String className,
            String subclassName,
            int classLevel,
            String hitDie,
            int hitDiceSpent,
            int availableHitDice
    ) {
        this(classProgressionId, null, null, className, subclassName, classLevel, hitDie, hitDiceSpent, availableHitDice, "NONE", null, "NONE");
    }
}
