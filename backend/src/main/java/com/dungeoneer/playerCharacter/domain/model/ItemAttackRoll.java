package com.dungeoneer.playerCharacter.domain.model;

public record ItemAttackRoll(
        String label,
        String diceFormula,
        Integer attackBonus
) {
    public ItemAttackRoll {
        label = label != null && !label.isBlank() ? label.trim() : null;
        diceFormula = diceFormula != null && !diceFormula.isBlank() ? diceFormula.trim() : "1d20";
    }
}
