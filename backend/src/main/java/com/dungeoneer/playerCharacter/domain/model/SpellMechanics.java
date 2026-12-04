package com.dungeoneer.playerCharacter.domain.model;

import java.util.List;

/**
 * Typed mechanical properties for a spell (damage, healing, temp HP, cantrip/upcast scaling, attack/save).
 */
public record SpellMechanics(
        AttackType attackType,
        String saveAbility,
        SaveEffect saveEffect,
        List<SpellDamageRoll> damageRolls,
        List<SpellHealingRoll> healingRolls,
        List<SpellTempHpRoll> tempHpRolls,
        String higherLevelsDescription
) {
    public SpellMechanics {
        damageRolls = damageRolls == null ? List.of() : List.copyOf(damageRolls);
        healingRolls = healingRolls == null ? List.of() : List.copyOf(healingRolls);
        tempHpRolls = tempHpRolls == null ? List.of() : List.copyOf(tempHpRolls);
    }

    public SpellMechanics(
            AttackType attackType,
            String saveAbility,
            SaveEffect saveEffect,
            List<SpellDamageRoll> damageRolls,
            List<SpellHealingRoll> healingRolls,
            String higherLevelsDescription
    ) {
        this(attackType, saveAbility, saveEffect, damageRolls, healingRolls, List.of(), higherLevelsDescription);
    }

    public static SpellMechanics empty() {
        return new SpellMechanics(AttackType.NONE, null, SaveEffect.NONE, List.of(), List.of(), List.of(), null);
    }

    public enum AttackType {
        NONE,
        MELEE_SPELL,
        RANGED_SPELL
    }

    public enum SaveEffect {
        NONE,
        HALF,
        NEGATES
    }

    public record SpellDamageRoll(
            int diceCount,
            String diceType,
            String damageType,
            boolean conditional,
            String conditionNote,
            boolean cantripScaling,
            int upcastDicePerLevel,
            List<String> damageTypeOptions
    ) {
        public SpellDamageRoll {
            damageTypeOptions = damageTypeOptions == null ? List.of() : List.copyOf(damageTypeOptions);
        }

        public SpellDamageRoll(
                int diceCount,
                String diceType,
                String damageType,
                boolean conditional,
                String conditionNote,
                boolean cantripScaling,
                int upcastDicePerLevel
        ) {
            this(diceCount, diceType, damageType, conditional, conditionNote, cantripScaling, upcastDicePerLevel, List.of());
        }
    }

    public record SpellHealingRoll(
            int diceCount,
            String diceType,
            int flatBonus,
            boolean addSpellcastingMod,
            int upcastDicePerLevel
    ) {}

    public record SpellTempHpRoll(
            int diceCount,
            String diceType,
            int flatBonus,
            boolean addSpellcastingMod,
            int upcastDicePerLevel,
            int upcastFlatPerLevel
    ) {
        public SpellTempHpRoll(
                int diceCount,
                String diceType,
                int flatBonus,
                boolean addSpellcastingMod,
                int upcastDicePerLevel
        ) {
            this(diceCount, diceType, flatBonus, addSpellcastingMod, upcastDicePerLevel, 0);
        }
    }
}
