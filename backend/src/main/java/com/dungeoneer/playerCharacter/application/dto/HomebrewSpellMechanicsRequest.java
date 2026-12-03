package com.dungeoneer.playerCharacter.application.dto;

import com.dungeoneer.playerCharacter.domain.model.SpellMechanics;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record HomebrewSpellMechanicsRequest(
        SpellMechanics.AttackType attackType,
        String saveAbility,
        SpellMechanics.SaveEffect saveEffect,
        @Valid List<DamageRollRequest> damageRolls,
        @Valid List<HealingRollRequest> healingRolls,
        String higherLevelsDescription
) {
    public record DamageRollRequest(
            @Min(1) @Max(100) int diceCount,
            @NotBlank String diceType,
            @NotBlank String damageType,
            boolean conditional,
            String conditionNote,
            boolean cantripScaling,
            @Min(0) @Max(20) int upcastDicePerLevel
    ) {}

    public record HealingRollRequest(
            @Min(1) @Max(100) int diceCount,
            @NotBlank String diceType,
            int flatBonus,
            boolean addSpellcastingMod,
            @Min(0) @Max(20) int upcastDicePerLevel
    ) {}

    public SpellMechanics toDomain() {
        List<SpellMechanics.SpellDamageRoll> dmg = damageRolls == null ? List.of() : damageRolls.stream()
                .map(d -> new SpellMechanics.SpellDamageRoll(
                        d.diceCount(), d.diceType(), d.damageType(),
                        d.conditional(), d.conditionNote(), d.cantripScaling(), d.upcastDicePerLevel()
                ))
                .toList();
        List<SpellMechanics.SpellHealingRoll> heal = healingRolls == null ? List.of() : healingRolls.stream()
                .map(h -> new SpellMechanics.SpellHealingRoll(
                        h.diceCount(), h.diceType(), h.flatBonus(), h.addSpellcastingMod(), h.upcastDicePerLevel()
                ))
                .toList();
        return new SpellMechanics(
                attackType != null ? attackType : SpellMechanics.AttackType.NONE,
                saveAbility,
                saveEffect != null ? saveEffect : SpellMechanics.SaveEffect.NONE,
                dmg,
                heal,
                higherLevelsDescription
        );
    }
}
