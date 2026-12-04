package com.dungeoneer.playerCharacter.domain.model;

import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;

import java.util.Collections;
import java.util.List;

public record ItemGrantedAction(
        String name,
        String actionType,
        String description,
        Integer attackBonus,
        List<DamageRoll> damageRolls,
        Integer maxCharges,
        String rechargeOn,
        List<ItemActionStatusEffect> statusEffects,
        String range,
        List<ItemAttackRoll> attackRolls
) {
    public ItemGrantedAction(
            String name,
            String actionType,
            String description,
            Integer attackBonus,
            List<DamageRoll> damageRolls,
            Integer maxCharges,
            String rechargeOn,
            List<ItemActionStatusEffect> statusEffects
    ) {
        this(name, actionType, description, attackBonus, damageRolls, maxCharges, rechargeOn, statusEffects, null, Collections.emptyList());
    }

    public ItemGrantedAction {
        if (name == null || name.trim().isEmpty()) {
            throw new CharacterValidationException("ItemGrantedAction must have a name.");
        }
        name = name.trim();
        actionType = actionType != null && !actionType.isBlank() ? actionType.trim().toUpperCase() : "ACTION";
        description = description != null ? description.trim() : "";
        if (maxCharges != null && maxCharges < 0) {
            throw new CharacterValidationException("ItemGrantedAction maxCharges cannot be negative.");
        }
        rechargeOn = rechargeOn != null && !rechargeOn.isBlank() ? rechargeOn.trim().toUpperCase() : "NONE";
        range = range != null && !range.trim().isEmpty() ? range.trim() : null;
        damageRolls = damageRolls != null ? Collections.unmodifiableList(damageRolls) : Collections.emptyList();
        statusEffects = statusEffects != null ? Collections.unmodifiableList(statusEffects) : Collections.emptyList();
        attackRolls = attackRolls != null ? Collections.unmodifiableList(attackRolls) : Collections.emptyList();
    }
}
