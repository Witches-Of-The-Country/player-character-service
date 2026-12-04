package com.dungeoneer.playerCharacter.application.dto;

import com.dungeoneer.playerCharacter.domain.model.SpellMechanics;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.List;

/**
 * Validated request DTO for typed spell mechanics (damage, healing, cantrip/upcast scaling, attack/save).
 */
public record SpellMechanicsRequest(
        SpellMechanics.AttackType attackType,
        String saveAbility,
        SpellMechanics.SaveEffect saveEffect,
        @Valid List<DamageRollRequest> damageRolls,
        @Valid List<HealingRollRequest> healingRolls,
        @Valid List<HealingRollRequest> tempHpRolls,
        String higherLevelsDescription
) {
    public SpellMechanicsRequest(
            SpellMechanics.AttackType attackType,
            String saveAbility,
            SpellMechanics.SaveEffect saveEffect,
            List<DamageRollRequest> damageRolls,
            List<HealingRollRequest> healingRolls,
            String higherLevelsDescription
    ) {
        this(attackType, saveAbility, saveEffect, damageRolls, healingRolls, List.of(), higherLevelsDescription);
    }

    public SpellMechanics toDomain() {
        SpellMechanics.AttackType resolvedAttack = attackType != null ? attackType : SpellMechanics.AttackType.NONE;
        SpellMechanics.SaveEffect resolvedSaveEffect = saveEffect != null ? saveEffect : SpellMechanics.SaveEffect.NONE;
        String resolvedSaveAbility = (saveAbility != null && !saveAbility.isBlank()) ? saveAbility.trim().toUpperCase() : null;
        String resolvedHigherLevels = (higherLevelsDescription != null && !higherLevelsDescription.isBlank())
                ? higherLevelsDescription.trim()
                : null;

        List<SpellMechanics.SpellDamageRoll> domainDamage = damageRolls == null
                ? List.of()
                : damageRolls.stream().map(DamageRollRequest::toDomain).toList();

        List<SpellMechanics.SpellHealingRoll> domainHealing = healingRolls == null
                ? List.of()
                : healingRolls.stream().map(HealingRollRequest::toDomain).toList();

        List<SpellMechanics.SpellTempHpRoll> domainTempHp = tempHpRolls == null
                ? List.of()
                : tempHpRolls.stream().map(HealingRollRequest::toTempHpDomain).toList();

        return new SpellMechanics(
                resolvedAttack,
                resolvedSaveAbility,
                resolvedSaveEffect,
                domainDamage,
                domainHealing,
                domainTempHp,
                resolvedHigherLevels
        );
    }

    public record DamageRollRequest(
            @Min(value = 1, message = "Dice count must be at least 1")
            int diceCount,

            @NotBlank(message = "Dice type is required")
            @Pattern(regexp = "^(?i)D(4|6|8|10|12|20|100)$", message = "Dice type must be one of D4, D6, D8, D10, D12, D20, D100")
            String diceType,

            @NotBlank(message = "Damage type is required")
            String damageType,

            boolean conditional,
            String conditionNote,
            boolean cantripScaling,

            @Min(value = 0, message = "Upcast dice per level cannot be negative")
            int upcastDicePerLevel
    ) {
        public SpellMechanics.SpellDamageRoll toDomain() {
            return new SpellMechanics.SpellDamageRoll(
                    diceCount,
                    diceType.trim().toUpperCase(),
                    damageType.trim().toUpperCase(),
                    conditional,
                    (conditionNote != null && !conditionNote.isBlank()) ? conditionNote.trim() : null,
                    cantripScaling,
                    upcastDicePerLevel
            );
        }
    }

    public record HealingRollRequest(
            @Min(value = 1, message = "Dice count must be at least 1")
            int diceCount,

            @NotBlank(message = "Dice type is required")
            @Pattern(regexp = "^(?i)D(4|6|8|10|12|20|100)$", message = "Dice type must be one of D4, D6, D8, D10, D12, D20, D100")
            String diceType,

            int flatBonus,
            boolean addSpellcastingMod,

            @Min(value = 0, message = "Upcast dice per level cannot be negative")
            int upcastDicePerLevel
    ) {
        public SpellMechanics.SpellHealingRoll toDomain() {
            return new SpellMechanics.SpellHealingRoll(
                    diceCount,
                    diceType.trim().toUpperCase(),
                    flatBonus,
                    addSpellcastingMod,
                    upcastDicePerLevel
            );
        }

        public SpellMechanics.SpellTempHpRoll toTempHpDomain() {
            return new SpellMechanics.SpellTempHpRoll(
                    diceCount,
                    diceType.trim().toUpperCase(),
                    flatBonus,
                    addSpellcastingMod,
                    upcastDicePerLevel
            );
        }
    }
}
