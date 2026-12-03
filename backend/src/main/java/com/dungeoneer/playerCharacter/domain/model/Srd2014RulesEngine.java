package com.dungeoneer.playerCharacter.domain.model;

import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Srd2014RulesEngine implements RulesEngine {

    public static final int[] XP_THRESHOLDS = {
            0,       // Level 1
            300,     // Level 2
            900,     // Level 3
            2700,    // Level 4
            6500,    // Level 5
            14000,   // Level 6
            23000,   // Level 7
            34000,   // Level 8
            48000,   // Level 9
            64000,   // Level 10
            85000,   // Level 11
            100000,  // Level 12
            120000,  // Level 13
            140000,  // Level 14
            165000,  // Level 15
            195000,  // Level 16
            225000,  // Level 17
            265000,  // Level 18
            305000,  // Level 19
            355000   // Level 20
    };

    @Override
    public Ruleset getRuleset() {
        return Ruleset.SRD_2014;
    }

    @Override
    public AbilityScores applyAbilityScoreIncreases(
            AbilityScores baseScores,
            Lineage lineage,
            Background background,
            Map<String, Integer> chosenBonuses
    ) {
        if (baseScores == null) {
            throw new CharacterValidationException("Base ability scores cannot be null.");
        }

        Map<String, Integer> totalBonuses = new HashMap<>();

        if (lineage != null && lineage.getAbilityBonuses() != null) {
            lineage.getAbilityBonuses().forEach((key, val) -> {
                if (key != null && val != null) {
                    totalBonuses.merge(normalizeAbility(key), val, Integer::sum);
                }
            });
        }

        if (chosenBonuses != null) {
            chosenBonuses.forEach((key, val) -> {
                if (key != null && val != null) {
                    totalBonuses.merge(normalizeAbility(key), val, Integer::sum);
                }
            });
        }

        int str = Math.min(20, baseScores.getStrength() + totalBonuses.getOrDefault("STRENGTH", 0));
        int dex = Math.min(20, baseScores.getDexterity() + totalBonuses.getOrDefault("DEXTERITY", 0));
        int con = Math.min(20, baseScores.getConstitution() + totalBonuses.getOrDefault("CONSTITUTION", 0));
        int intel = Math.min(20, baseScores.getIntelligence() + totalBonuses.getOrDefault("INTELLIGENCE", 0));
        int wis = Math.min(20, baseScores.getWisdom() + totalBonuses.getOrDefault("WISDOM", 0));
        int cha = Math.min(20, baseScores.getCharisma() + totalBonuses.getOrDefault("CHARISMA", 0));

        return new AbilityScores(str, dex, con, intel, wis, cha);
    }

    @Override
    public int calculateMaxHitPoints(
            int level,
            HitDiceEnum hitDice,
            int constitutionModifier,
            HpCalculationMethod hpCalculationMethod,
            List<Integer> rolledHpPerLevel
    ) {
        if (level < 1 || level > 20) {
            throw new CharacterValidationException("Level must be between 1 and 20. Provided: " + level);
        }
        if (hitDice == null) {
            throw new CharacterValidationException("Hit dice cannot be null.");
        }

        HpCalculationMethod calcMethod = (hpCalculationMethod != null) ? hpCalculationMethod : HpCalculationMethod.MAX;

        // Level 1 HP
        int totalHp = Math.max(1, hitDice.getDieValue() + constitutionModifier);

        if (level == 1) {
            return totalHp;
        }

        if (calcMethod == HpCalculationMethod.ROLLED) {
            int neededRolls = level - 1;
            if (rolledHpPerLevel == null || rolledHpPerLevel.size() != neededRolls) {
                throw new CharacterValidationException(
                        "Rolled HP requires exactly " + neededRolls + " rolls for level " + level + ". Provided: " +
                                (rolledHpPerLevel == null ? "null" : rolledHpPerLevel.size())
                );
            }
            for (int rolled : rolledHpPerLevel) {
                if (rolled < 1 || rolled > hitDice.getDieValue()) {
                    throw new CharacterValidationException(
                            "Rolled HP value " + rolled + " is outside valid range for " + hitDice + " (1-" + hitDice.getDieValue() + ")"
                    );
                }
                totalHp += Math.max(1, rolled + constitutionModifier);
            }
        } else if (calcMethod == HpCalculationMethod.AVERAGE) {
            int avgPerLevel = hitDice.getAverageHp();
            for (int lvl = 2; lvl <= level; lvl++) {
                totalHp += Math.max(1, avgPerLevel + constitutionModifier);
            }
        } else {
            // MAX
            int maxPerLevel = hitDice.getDieValue();
            for (int lvl = 2; lvl <= level; lvl++) {
                totalHp += Math.max(1, maxPerLevel + constitutionModifier);
            }
        }

        return totalHp;
    }

    @Override
    public int calculateArmorClass(int dexterityModifier) {
        return 10 + dexterityModifier;
    }

    @Override
    public int calculateArmorClass(
            int dexterityModifier,
            ArmorMechanics armor,
            ArmorMechanics shield,
            int extraBonus,
            boolean hasBarbarianUnarmoredDefense,
            int constitutionModifier,
            boolean hasMonkUnarmoredDefense,
            int wisdomModifier
    ) {
        int baseAc;
        if (armor == null) {
            // Unarmored
            if (hasBarbarianUnarmoredDefense) {
                baseAc = 10 + dexterityModifier + constitutionModifier;
            } else if (hasMonkUnarmoredDefense) {
                baseAc = 10 + dexterityModifier + wisdomModifier;
            } else {
                baseAc = 10 + dexterityModifier;
            }
        } else {
            baseAc = switch (armor.armorCategory()) {
                case HEAVY -> armor.baseAc() + armor.magicBonus();
                case MEDIUM -> armor.baseAc() + armor.magicBonus() + Math.min(dexterityModifier, 2);
                case LIGHT -> armor.baseAc() + armor.magicBonus() + dexterityModifier;
                case ROBE -> {
                    int unarmoredBase = 10 + dexterityModifier;
                    if (hasBarbarianUnarmoredDefense) {
                        unarmoredBase = 10 + dexterityModifier + constitutionModifier;
                    } else if (hasMonkUnarmoredDefense) {
                        unarmoredBase = 10 + dexterityModifier + wisdomModifier;
                    }
                    int robeBase = Math.max(armor.baseAc() + dexterityModifier, unarmoredBase);
                    yield robeBase + armor.magicBonus();
                }
                case SHIELD -> 10 + dexterityModifier;
            };
        }

        int shieldBonus = 0;
        if (shield != null && shield.armorCategory() == ArmorCategory.SHIELD) {
            shieldBonus = shield.baseAc() + shield.magicBonus();
        }

        return baseAc + shieldBonus + extraBonus;
    }

    @Override
    public int calculateInitiativeBonus(int dexterityModifier) {
        return dexterityModifier;
    }

    @Override
    public int calculateProficiencyBonus(int level) {
        return (level - 1) / 4 + 2;
    }

    @Override
    public int calculateSpeed(Lineage lineage) {
        return (lineage != null && lineage.getSpeed() > 0) ? lineage.getSpeed() : 30;
    }

    @Override
    public int getXpForLevel(int level) {
        if (level < 1 || level > 20) {
            throw new CharacterValidationException("Level must be between 1 and 20. Provided: " + level);
        }
        return XP_THRESHOLDS[level - 1];
    }

    @Override
    public int getLevelForXp(int experiencePoints) {
        if (experiencePoints < 0) {
            throw new CharacterValidationException("Experience points cannot be negative.");
        }
        for (int i = XP_THRESHOLDS.length - 1; i >= 0; i--) {
            if (experiencePoints >= XP_THRESHOLDS[i]) {
                return i + 1;
            }
        }
        return 1;
    }

    @Override
    public int calculateHitDieHealing(int dieRoll, int constitutionModifier) {
        return Math.max(0, dieRoll + constitutionModifier);
    }

    @Override
    public int calculateHitDiceRecovery(int totalCharacterLevel) {
        return Math.max(1, totalCharacterLevel / 2);
    }

    private static final int[][] FULL_CASTER_SLOTS = {
            // 1st..9th level slots for caster levels 1..20
            {2, 0, 0, 0, 0, 0, 0, 0, 0}, // 1
            {3, 0, 0, 0, 0, 0, 0, 0, 0}, // 2
            {4, 2, 0, 0, 0, 0, 0, 0, 0}, // 3
            {4, 3, 0, 0, 0, 0, 0, 0, 0}, // 4
            {4, 3, 2, 0, 0, 0, 0, 0, 0}, // 5
            {4, 3, 3, 0, 0, 0, 0, 0, 0}, // 6
            {4, 3, 3, 1, 0, 0, 0, 0, 0}, // 7
            {4, 3, 3, 2, 0, 0, 0, 0, 0}, // 8
            {4, 3, 3, 3, 1, 0, 0, 0, 0}, // 9
            {4, 3, 3, 3, 2, 0, 0, 0, 0}, // 10
            {4, 3, 3, 3, 2, 1, 0, 0, 0}, // 11
            {4, 3, 3, 3, 2, 1, 0, 0, 0}, // 12
            {4, 3, 3, 3, 2, 1, 1, 0, 0}, // 13
            {4, 3, 3, 3, 2, 1, 1, 0, 0}, // 14
            {4, 3, 3, 3, 2, 1, 1, 1, 0}, // 15
            {4, 3, 3, 3, 2, 1, 1, 1, 0}, // 16
            {4, 3, 3, 3, 2, 1, 1, 1, 1}, // 17
            {4, 3, 3, 3, 3, 1, 1, 1, 1}, // 18
            {4, 3, 3, 3, 3, 2, 1, 1, 1}, // 19
            {4, 3, 3, 3, 3, 2, 2, 1, 1}  // 20
    };

    @Override
    public Map<Integer, Integer> calculateStandardSpellSlots(List<CasterProgression> casters) {
        if (casters == null || casters.isEmpty()) {
            return Map.of();
        }
        int effectiveLevel = 0;
        for (CasterProgression c : casters) {
            if (c.classLevel() <= 0 || c.spellcastingType() == null) continue;
            switch (c.spellcastingType()) {
                case FULL -> effectiveLevel += c.classLevel();
                case HALF -> effectiveLevel += c.classLevel() / 2;
                case THIRD -> effectiveLevel += c.classLevel() / 3;
                case PACT, NONE -> { /* Pact Magic is tracked separately */ }
            }
        }
        return slotsForEffectiveLevel(effectiveLevel);
    }

    public static Map<Integer, Integer> slotsForEffectiveLevel(int effectiveLevel) {
        if (effectiveLevel <= 0) {
            return Map.of();
        }
        int idx = Math.min(20, effectiveLevel) - 1;
        int[] row = FULL_CASTER_SLOTS[idx];
        Map<Integer, Integer> result = new java.util.LinkedHashMap<>();
        for (int i = 0; i < row.length; i++) {
            if (row[i] > 0) {
                result.put(i + 1, row[i]);
            }
        }
        return result;
    }

    @Override
    public PactSlotProgression calculatePactMagicSlots(int warlockLevel) {
        if (warlockLevel <= 0) {
            return new PactSlotProgression(0, 0);
        }
        int count = warlockLevel == 1 ? 1 : (warlockLevel <= 10 ? 2 : (warlockLevel <= 16 ? 3 : 4));
        int level = Math.min(5, (warlockLevel + 1) / 2);
        return new PactSlotProgression(count, level);
    }

    @Override
    public int calculateSpellSaveDc(int proficiencyBonus, int abilityModifier) {
        return 8 + proficiencyBonus + abilityModifier;
    }

    @Override
    public int calculateSpellAttackBonus(int proficiencyBonus, int abilityModifier) {
        return proficiencyBonus + abilityModifier;
    }

    @Override
    public int calculateMaxPreparedSpells(String classSlug, int classLevel, int abilityModifier) {
        if (classLevel <= 0) return 0;
        String slug = classSlug == null ? "" : classSlug.trim().toLowerCase();
        if ("paladin".equals(slug)) {
            return Math.max(1, (classLevel / 2) + abilityModifier);
        }
        return Math.max(1, classLevel + abilityModifier);
    }

    @Override
    public int calculateCantripDiceCount(int baseDiceCount, int totalCharacterLevel) {
        int multiplier = totalCharacterLevel >= 17 ? 4 : (totalCharacterLevel >= 11 ? 3 : (totalCharacterLevel >= 5 ? 2 : 1));
        return Math.max(1, baseDiceCount) * multiplier;
    }

    @Override
    public int calculateUpcastDiceCount(int baseDiceCount, int baseSpellLevel, int castLevel, int upcastDicePerLevel) {
        int extraLevels = Math.max(0, castLevel - baseSpellLevel);
        return Math.max(0, baseDiceCount + (extraLevels * Math.max(0, upcastDicePerLevel)));
    }

    @Override
    public int calculateExhaustionRecovery(int currentExhaustion) {
        return Math.max(0, currentExhaustion - 1);
    }

    @Override
    public EncumbranceProfile calculateEncumbrance(int effectiveStrength, String creatureSize, double carriedWeightKg) {
        int str = Math.max(1, Math.min(30, effectiveStrength));
        double mult = RulesEngine.sizeMultiplierFor(creatureSize);
        double weight = ItemWeightParser.roundKg(carriedWeightKg);

        double encumberedThreshold = ItemWeightParser.roundKg(2.5 * str * mult);
        double heavilyEncumberedThreshold = ItemWeightParser.roundKg(5.0 * str * mult);
        double carryingCapacity = ItemWeightParser.roundKg(7.5 * str * mult);

        EncumbranceStatus status;
        int speedPenaltyFeet;
        if (weight > carryingCapacity) {
            status = EncumbranceStatus.OVER_CAPACITY;
            speedPenaltyFeet = 0; // Effective speed capped at 5 ft by hydrator
        } else if (weight > heavilyEncumberedThreshold) {
            status = EncumbranceStatus.HEAVILY_ENCUMBERED;
            speedPenaltyFeet = 20;
        } else if (weight > encumberedThreshold) {
            status = EncumbranceStatus.ENCUMBERED;
            speedPenaltyFeet = 10;
        } else {
            status = EncumbranceStatus.NORMAL;
            speedPenaltyFeet = 0;
        }

        return new EncumbranceProfile(
                weight,
                carryingCapacity,
                encumberedThreshold,
                heavilyEncumberedThreshold,
                status,
                speedPenaltyFeet
        );
    }

    public static String normalizeAbility(String name) {
        if (name == null) return "";
        String s = name.trim().toUpperCase();
        return switch (s) {
            case "STR", "STRENGTH", "FOR", "FORCA", "FORÇA" -> "STRENGTH";
            case "DEX", "DEXTERITY", "DES", "DESTREZA" -> "DEXTERITY";
            case "CON", "CONSTITUTION", "CONSTITUICAO", "CONSTITUIÇÃO" -> "CONSTITUTION";
            case "INT", "INTELLIGENCE", "INTELIGENCIA", "INTELIGÊNCIA" -> "INTELLIGENCE";
            case "WIS", "WISDOM", "SAB", "SABEDORIA" -> "WISDOM";
            case "CHA", "CHARISMA", "CAR", "CARISMA" -> "CHARISMA";
            default -> s;
        };
    }
}
