package com.dungeoneer.playerCharacter.application.dto;

import com.dungeoneer.playerCharacter.domain.model.DamageRoll;
import com.dungeoneer.playerCharacter.domain.model.ItemActionStatusEffect;
import com.dungeoneer.playerCharacter.domain.model.ItemAttackRoll;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

public record CharacterActionDto(
        UUID id,
        String name,
        String actionType,
        String category,
        Integer attackBonus,
        List<DamageRoll> damageRolls,
        String versatileDice,
        String description,
        Integer currentCharges,
        Integer maxCharges,
        String range,
        List<ItemActionStatusEffect> statusEffects,
        List<ItemAttackRoll> attackRolls
) {
    public CharacterActionDto(
            UUID id,
            String name,
            String actionType,
            String category,
            Integer attackBonus,
            List<DamageRoll> damageRolls,
            String versatileDice,
            String description,
            Integer currentCharges,
            Integer maxCharges,
            String range,
            List<ItemActionStatusEffect> statusEffects
    ) {
        this(id, name, actionType, category, attackBonus, damageRolls, versatileDice, description, currentCharges, maxCharges, range, statusEffects, Collections.emptyList());
    }

    public CharacterActionDto(
            UUID id,
            String name,
            String actionType,
            String category,
            Integer attackBonus,
            List<DamageRoll> damageRolls,
            String versatileDice,
            String description,
            Integer currentCharges,
            Integer maxCharges
    ) {
        this(id, name, actionType, category, attackBonus, damageRolls, versatileDice, description, currentCharges, maxCharges, null, Collections.emptyList(), Collections.emptyList());
    }

    public CharacterActionDto(
            String name,
            String actionType,
            String category,
            Integer attackBonus,
            List<DamageRoll> damageRolls,
            String versatileDice,
            String description,
            Integer currentCharges,
            Integer maxCharges
    ) {
        this(null, name, actionType, category, attackBonus, damageRolls, versatileDice, description, currentCharges, maxCharges, null, Collections.emptyList(), Collections.emptyList());
    }
}
