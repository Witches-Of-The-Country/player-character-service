package com.dungeoneer.playerCharacter.domain.model;

import java.util.List;
import java.util.Map;

public interface RulesEngine {

    Ruleset getRuleset();

    AbilityScores applyAbilityScoreIncreases(
            AbilityScores baseScores,
            Lineage lineage,
            Background background,
            Map<String, Integer> chosenBonuses
    );

    int calculateMaxHitPoints(
            int level,
            HitDiceEnum hitDice,
            int constitutionModifier,
            HpCalculationMethod hpCalculationMethod,
            List<Integer> rolledHpPerLevel
    );

    int calculateArmorClass(int dexterityModifier);

    int calculateArmorClass(
            int dexterityModifier,
            ArmorMechanics armor,
            ArmorMechanics shield,
            int extraBonus,
            boolean hasBarbarianUnarmoredDefense,
            int constitutionModifier,
            boolean hasMonkUnarmoredDefense,
            int wisdomModifier
    );

    int calculateInitiativeBonus(int dexterityModifier);

    int calculateProficiencyBonus(int level);

    int calculateSpeed(Lineage lineage);

    int getXpForLevel(int level);

    int getLevelForXp(int experiencePoints);

    int calculateHitDieHealing(int dieRoll, int constitutionModifier);

    int calculateHitDiceRecovery(int totalCharacterLevel);

    int calculateExhaustionRecovery(int currentExhaustion);

    record CasterProgression(SpellcastingType spellcastingType, int classLevel) {}

    record PactSlotProgression(int slotCount, int slotLevel) {}

    Map<Integer, Integer> calculateStandardSpellSlots(List<CasterProgression> casters);

    PactSlotProgression calculatePactMagicSlots(int warlockLevel);

    int calculateSpellSaveDc(int proficiencyBonus, int abilityModifier);

    int calculateSpellAttackBonus(int proficiencyBonus, int abilityModifier);

    int calculateMaxPreparedSpells(String classSlug, int classLevel, int abilityModifier);

    int calculateCantripDiceCount(int baseDiceCount, int totalCharacterLevel);

    int calculateUpcastDiceCount(int baseDiceCount, int baseSpellLevel, int castLevel, int upcastDicePerLevel);

    static RulesEngine forRuleset(Ruleset ruleset) {
        if (ruleset == Ruleset.SRD_2024) {
            return new Srd2024RulesEngine();
        }
        return new Srd2014RulesEngine();
    }
}
