package com.dungeoneer.playerCharacter.application.dto;

import com.dungeoneer.playerCharacter.domain.model.ArmorCategory;
import com.dungeoneer.playerCharacter.domain.model.ArmorMechanics;
import com.dungeoneer.playerCharacter.domain.model.ConsumableEffectType;
import com.dungeoneer.playerCharacter.domain.model.ConsumableMechanics;
import com.dungeoneer.playerCharacter.domain.model.DamageRoll;
import com.dungeoneer.playerCharacter.domain.model.DamageType;
import com.dungeoneer.playerCharacter.domain.model.EmptyItemMechanics;
import com.dungeoneer.playerCharacter.domain.model.ItemActionStatusEffect;
import com.dungeoneer.playerCharacter.domain.model.ItemAttackRoll;
import com.dungeoneer.playerCharacter.domain.model.ItemGrantedAction;
import com.dungeoneer.playerCharacter.domain.model.ItemMechanics;
import com.dungeoneer.playerCharacter.domain.model.WeaponMechanics;
import com.dungeoneer.playerCharacter.domain.model.WeaponProperty;

import java.util.ArrayList;
import java.util.List;

public record HomebrewItemMechanicsRequest(
        String type,
        List<HomebrewDamageRollRequest> damageRolls,
        String versatileDice,
        Integer magicBonus,
        List<String> properties,
        List<String> weaponProperties,
        String range,
        List<HomebrewItemActionRequest> actions,
        String armorCategory,
        Integer baseAc,
        Integer strengthRequirement,
        Boolean stealthDisadvantage,
        String effectType,
        String diceFormula,
        String effectDescription
) {
    public HomebrewItemMechanicsRequest(
            String type,
            List<HomebrewDamageRollRequest> damageRolls,
            String versatileDice,
            Integer magicBonus,
            List<String> properties,
            String armorCategory,
            Integer baseAc,
            Integer strengthRequirement,
            Boolean stealthDisadvantage,
            String effectType,
            String diceFormula,
            String effectDescription
    ) {
        this(type, damageRolls, versatileDice, magicBonus, properties, null, null, null, armorCategory, baseAc, strengthRequirement, stealthDisadvantage, effectType, diceFormula, effectDescription);
    }
    public ItemMechanics toDomain(String fallbackItemCategory) {
        String effectiveType = type;
        if (effectiveType == null || effectiveType.isBlank()) {
            if ((damageRolls != null && !damageRolls.isEmpty()) || properties != null || versatileDice != null) {
                effectiveType = "WEAPON";
            } else if (armorCategory != null || baseAc != null) {
                effectiveType = "ARMOR";
            } else if (effectType != null) {
                effectiveType = "CONSUMABLE";
            } else if (fallbackItemCategory != null) {
                effectiveType = fallbackItemCategory.trim().toUpperCase();
            }
        }

        if (effectiveType != null) {
            switch (effectiveType.toUpperCase()) {
                case "WEAPON" -> {
                    List<DamageRoll> rolls = new ArrayList<>();
                    if (damageRolls != null) {
                        for (HomebrewDamageRollRequest dr : damageRolls) {
                            if (dr != null) {
                                String formula = dr.resolvedDiceFormula();
                                if (formula != null && !formula.isBlank()) {
                                    DamageType dt = DamageType.SLASHING;
                                    if (dr.damageType() != null && !dr.damageType().isBlank()) {
                                        try {
                                            dt = DamageType.valueOf(dr.damageType().trim().toUpperCase());
                                        } catch (Exception ignored) {
                                        }
                                    }
                                    rolls.add(new DamageRoll(formula.trim(), dt, Boolean.TRUE.equals(dr.conditional()), dr.conditionNote()));
                                }
                            }
                        }
                    }
                    if (rolls.isEmpty()) {
                        rolls.add(new DamageRoll("1d4", DamageType.BLUDGEONING));
                    }
                    List<WeaponProperty> props = new ArrayList<>();
                    List<String> effectiveProps = properties != null ? properties : weaponProperties;
                    if (effectiveProps != null) {
                        for (String p : effectiveProps) {
                            if (p != null && !p.isBlank()) {
                                try {
                                    props.add(WeaponProperty.valueOf(p.trim().toUpperCase()));
                                } catch (Exception ignored) {
                                }
                            }
                        }
                    }
                    String normalizedVersatile = (versatileDice != null && !versatileDice.isBlank()) ? versatileDice.trim() : null;
                    String normalizedRange = (range != null && !range.isBlank()) ? range.trim() : null;
                    List<ItemGrantedAction> domainActions = new ArrayList<>();
                    if (actions != null) {
                        for (HomebrewItemActionRequest act : actions) {
                            if (act != null && act.name() != null && !act.name().isBlank()) {
                                List<DamageRoll> actRolls = new ArrayList<>();
                                if (act.damageRolls() != null) {
                                    for (HomebrewDamageRollRequest dr : act.damageRolls()) {
                                        if (dr != null) {
                                            String formula = dr.resolvedDiceFormula();
                                            if (formula != null && !formula.isBlank()) {
                                                DamageType dt = DamageType.SLASHING;
                                                if (dr.damageType() != null && !dr.damageType().isBlank()) {
                                                    try {
                                                        dt = DamageType.valueOf(dr.damageType().trim().toUpperCase());
                                                    } catch (Exception ignored) {
                                                    }
                                                }
                                                actRolls.add(new DamageRoll(formula.trim(), dt, Boolean.TRUE.equals(dr.conditional()), dr.conditionNote()));
                                            }
                                        }
                                    }
                                }
                                List<ItemActionStatusEffect> actEffects = new ArrayList<>();
                                if (act.statusEffects() != null) {
                                    for (var se : act.statusEffects()) {
                                        if (se != null && ((se.statusEffectId() != null && !se.statusEffectId().isBlank()) || (se.statusEffectName() != null && !se.statusEffectName().isBlank()))) {
                                            actEffects.add(new ItemActionStatusEffect(
                                                    se.statusEffectId(),
                                                    se.statusEffectName(),
                                                    se.triggerType(),
                                                    se.saveAbility(),
                                                    se.durationRounds(),
                                                    se.targetType()
                                            ));
                                        }
                                    }
                                }
                                List<ItemAttackRoll> actAttackRolls = new ArrayList<>();
                                if (act.attackRolls() != null) {
                                    for (var ar : act.attackRolls()) {
                                        if (ar != null) {
                                            actAttackRolls.add(new ItemAttackRoll(
                                                    ar.label(),
                                                    ar.diceFormula(),
                                                    ar.attackBonus()
                                            ));
                                        }
                                    }
                                }
                                Integer effectiveAttackBonus = act.attackBonus();
                                if (effectiveAttackBonus == null && !actAttackRolls.isEmpty()) {
                                    effectiveAttackBonus = actAttackRolls.get(0).attackBonus();
                                }
                                domainActions.add(new ItemGrantedAction(
                                        act.name(),
                                        act.actionType(),
                                        act.description(),
                                        effectiveAttackBonus,
                                        actRolls,
                                        act.maxCharges(),
                                        act.rechargeOn(),
                                        actEffects,
                                        act.range(),
                                        actAttackRolls
                                ));
                            }
                        }
                    }
                    return new WeaponMechanics(
                            rolls,
                            normalizedVersatile,
                            magicBonus != null ? magicBonus : 0,
                            props,
                            normalizedRange,
                            domainActions
                    );
                }
                case "ARMOR" -> {
                    ArmorCategory cat = ArmorCategory.LIGHT;
                    if (armorCategory != null && !armorCategory.isBlank()) {
                        try {
                            cat = ArmorCategory.valueOf(armorCategory.trim().toUpperCase());
                        } catch (Exception ignored) {
                        }
                    }
                    return new ArmorMechanics(
                            cat,
                            baseAc != null ? baseAc : 10,
                            magicBonus != null ? magicBonus : 0,
                            strengthRequirement != null ? strengthRequirement : 0,
                            Boolean.TRUE.equals(stealthDisadvantage)
                    );
                }
                case "CONSUMABLE" -> {
                    ConsumableEffectType et = ConsumableEffectType.BUFF_UTILITY;
                    if (effectType != null && !effectType.isBlank()) {
                        try {
                            et = ConsumableEffectType.valueOf(effectType.trim().toUpperCase());
                        } catch (Exception ignored) {
                        }
                    }
                    String normalizedFormula = (diceFormula != null && !diceFormula.isBlank()) ? diceFormula.trim() : null;
                    return new ConsumableMechanics(
                            et,
                            normalizedFormula,
                            effectDescription != null ? effectDescription : ""
                    );
                }
            }
        }
        return new EmptyItemMechanics();
    }
}
