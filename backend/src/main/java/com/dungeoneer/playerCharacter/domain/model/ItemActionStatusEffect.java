package com.dungeoneer.playerCharacter.domain.model;

public record ItemActionStatusEffect(
        String statusEffectId,
        String statusEffectName,
        String triggerType,
        String saveAbility,
        Integer durationRounds,
        String targetType
) {
    public ItemActionStatusEffect {
        statusEffectId = statusEffectId != null ? statusEffectId.trim() : null;
        statusEffectName = statusEffectName != null ? statusEffectName.trim() : null;
        triggerType = triggerType != null && !triggerType.isBlank() ? triggerType.trim().toUpperCase() : "ON_HIT";
        saveAbility = saveAbility != null && !saveAbility.isBlank() ? saveAbility.trim().toUpperCase() : null;
        targetType = targetType != null && !targetType.isBlank() ? targetType.trim().toUpperCase() : "TARGET";
    }
}
