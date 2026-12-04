package com.dungeoneer.playerCharacter.application.dto;

import java.util.List;

public record HomebrewItemActionRequest(
        String name,
        String actionType,
        String description,
        Integer attackBonus,
        List<HomebrewDamageRollRequest> damageRolls,
        Integer maxCharges,
        String rechargeOn,
        List<HomebrewItemActionStatusEffectRequest> statusEffects,
        String range,
        List<HomebrewItemAttackRollRequest> attackRolls
) {
    public record HomebrewItemAttackRollRequest(
            String label,
            String diceFormula,
            Integer attackBonus
    ) {}

    public record HomebrewItemActionStatusEffectRequest(
            String statusEffectId,
            String statusEffectName,
            String triggerType,
            String saveAbility,
            Integer durationRounds,
            String targetType
    ) {}
}
