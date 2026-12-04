package com.dungeoneer.playerCharacter.application.service;

import com.dungeoneer.playerCharacter.adapter.out.persistence.CharacterSpellSlotJpaEntity;
import com.dungeoneer.playerCharacter.adapter.out.persistence.SpringDataCharacterSpellSlotRepository;
import com.dungeoneer.playerCharacter.application.dto.CharacterActionDto;
import com.dungeoneer.playerCharacter.application.dto.CharacterClassSummaryDto;
import com.dungeoneer.playerCharacter.application.dto.CharacterFeatDto;
import com.dungeoneer.playerCharacter.application.dto.CharacterItemDto;
import com.dungeoneer.playerCharacter.application.dto.CharacterSheetResult;
import com.dungeoneer.playerCharacter.application.dto.CharacterSpellSlotDto;
import com.dungeoneer.playerCharacter.application.dto.CombatStateDto;
import com.dungeoneer.playerCharacter.application.dto.CurrencyPouchDto;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
import org.springframework.beans.factory.annotation.Autowired;
import com.dungeoneer.playerCharacter.domain.model.AbilityScores;
import com.dungeoneer.playerCharacter.domain.model.Archetype;
import com.dungeoneer.playerCharacter.domain.model.ArmorCategory;
import com.dungeoneer.playerCharacter.domain.model.ArmorMechanics;
import com.dungeoneer.playerCharacter.domain.model.Background;
import com.dungeoneer.playerCharacter.domain.model.CharacterFeat;
import com.dungeoneer.playerCharacter.domain.model.CharacterItem;
import com.dungeoneer.playerCharacter.domain.model.DamageRoll;
import com.dungeoneer.playerCharacter.domain.model.DamageType;
import com.dungeoneer.playerCharacter.domain.model.EncumbranceProfile;
import com.dungeoneer.playerCharacter.domain.model.EncumbranceStatus;
import com.dungeoneer.playerCharacter.domain.model.ItemGrantedAction;
import com.dungeoneer.playerCharacter.domain.model.EquipmentSlot;
import com.dungeoneer.playerCharacter.domain.model.Feat;
import com.dungeoneer.playerCharacter.domain.model.FeatChargeCalculator;
import com.dungeoneer.playerCharacter.domain.model.Item;
import com.dungeoneer.playerCharacter.domain.model.Lineage;
import com.dungeoneer.playerCharacter.domain.model.MechanicalEffects;
import com.dungeoneer.playerCharacter.domain.model.PlayerCharacter;
import com.dungeoneer.playerCharacter.domain.model.RulesEngine;
import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.playerCharacter.domain.model.SpellPreparationType;
import com.dungeoneer.playerCharacter.domain.model.SpellcastingType;
import com.dungeoneer.playerCharacter.domain.model.Subclass;
import com.dungeoneer.playerCharacter.domain.model.Srd2014RulesEngine;
import com.dungeoneer.playerCharacter.domain.model.Srd2024RulesEngine;
import com.dungeoneer.playerCharacter.domain.model.WeaponMechanics;
import com.dungeoneer.playerCharacter.domain.model.WeaponProperty;
import com.dungeoneer.playerCharacter.domain.model.WondrousMechanics;

import java.util.ArrayList;
import java.util.regex.Pattern;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@org.springframework.stereotype.Component
public class CharacterSheetHydrator {

    private final ReferenceDataRepository referenceDataRepository;
    private static final Pattern TRAILING_DICE_MOD_PATTERN = Pattern.compile("([+-]\\d+)$");

    private final SpringDataCharacterSpellSlotRepository spellSlotRepository;
    private final StatusEffectService statusEffectService;

    @Autowired
    public CharacterSheetHydrator(
            ReferenceDataRepository referenceDataRepository,
            SpringDataCharacterSpellSlotRepository spellSlotRepository,
            StatusEffectService statusEffectService
    ) {
        this.referenceDataRepository = referenceDataRepository;
        this.spellSlotRepository = spellSlotRepository;
        this.statusEffectService = statusEffectService;
    }

    public CharacterSheetHydrator(ReferenceDataRepository referenceDataRepository) {
        this(referenceDataRepository, null, null);
    }

    public CharacterSheetResult hydrate(PlayerCharacter character) {
        return hydrate(character, null);
    }

    public CharacterSheetResult hydrate(PlayerCharacter character, List<CharacterSpellSlotDto> preloadedSpellSlots) {
        List<UUID> archetypeIds = character.getClassProgressions().stream()
                .map(com.dungeoneer.playerCharacter.domain.model.ClassProgression::getArchetypeId)
                .toList();
        List<UUID> subclassIds = character.getClassProgressions().stream()
                .map(com.dungeoneer.playerCharacter.domain.model.ClassProgression::getSubclassId)
                .toList();
        List<UUID> itemIds = character.getItems().stream()
                .map(CharacterItem::getItemId)
                .toList();
        List<UUID> featIds = character.getFeats().stream()
                .map(CharacterFeat::getFeatId)
                .toList();

        Map<UUID, Archetype> archetypeMap = ReferenceBatchHelper.resolve(
                archetypeIds, referenceDataRepository::findArchetypesByIds, referenceDataRepository::findArchetypeById);
        Map<UUID, Subclass> subclassMap = ReferenceBatchHelper.resolve(
                subclassIds, referenceDataRepository::findSubclassesByIds, referenceDataRepository::findSubclassById);
        Map<UUID, Item> itemMap = ReferenceBatchHelper.resolve(
                itemIds, referenceDataRepository::findItemsByIds, referenceDataRepository::findItemById);
        Map<UUID, Feat> featMap = ReferenceBatchHelper.resolve(
                featIds, referenceDataRepository::findFeatsByIds, referenceDataRepository::findFeatById);

        Archetype archetype = !character.getClassProgressions().isEmpty()
                ? archetypeMap.get(character.getClassProgressions().get(0).getArchetypeId())
                : null;

        Lineage lineage = referenceDataRepository.findLineageById(character.getLineageId()).orElse(null);
        Background background = referenceDataRepository.findBackgroundById(character.getBackgroundId()).orElse(null);

        List<CharacterClassSummaryDto> classes = new ArrayList<>();
        for (com.dungeoneer.playerCharacter.domain.model.ClassProgression cp : character.getClassProgressions()) {
            Archetype arch = archetypeMap.get(cp.getArchetypeId());
            String cName = arch != null ? arch.getName() : "Unknown";
            String hitDie = arch != null && arch.getHitDice() != null ? arch.getHitDice().name() : "D8";
            Subclass sc = cp.getSubclassId() != null ? subclassMap.get(cp.getSubclassId()) : null;
            String scName = sc != null ? sc.getName() : null;

            SpellcastingType effectiveCastingType = (sc != null && sc.getSpellcastingType() != null && sc.getSpellcastingType() != SpellcastingType.NONE)
                    ? sc.getSpellcastingType()
                    : (arch != null && arch.getSpellcastingType() != null ? arch.getSpellcastingType() : SpellcastingType.NONE);
            String effectiveCastingAbility = (sc != null && sc.getSpellcastingAbility() != null)
                    ? sc.getSpellcastingAbility()
                    : (arch != null ? arch.getSpellcastingAbility() : null);
            SpellPreparationType effectivePrepType = (sc != null && sc.getSpellPreparationType() != null && sc.getSpellPreparationType() != SpellPreparationType.NONE)
                    ? sc.getSpellPreparationType()
                    : (arch != null && arch.getSpellPreparationType() != null ? arch.getSpellPreparationType() : SpellPreparationType.NONE);

            classes.add(new CharacterClassSummaryDto(
                    cp.getId(),
                    cp.getArchetypeId(),
                    cp.getSubclassId(),
                    cName,
                    scName,
                    cp.getClassLevel(),
                    hitDie,
                    cp.getHitDiceSpent(),
                    cp.getAvailableHitDice(),
                    effectiveCastingType.name(),
                    effectiveCastingAbility,
                    effectivePrepType.name()
            ));
        }

        List<CharacterSpellSlotDto> spellSlots;
        if (preloadedSpellSlots != null) {
            spellSlots = preloadedSpellSlots;
        } else if (spellSlotRepository != null) {
            spellSlots = spellSlotRepository.findByCharacterIdOrderBySlotTypeAscSpellLevelAsc(character.getId())
                    .stream()
                    .map(e -> new CharacterSpellSlotDto(
                            e.getId(),
                            e.getSlotType(),
                            e.getSpellLevel(),
                            e.getSlotsMax(),
                            e.getSlotsUsed(),
                            Math.max(0, e.getSlotsMax() - e.getSlotsUsed()),
                            e.isManualOverride()
                    ))
                    .toList();
        } else {
            spellSlots = Collections.emptyList();
        }

        CombatStateDto combatState = statusEffectService != null
                ? statusEffectService.computeCombatStateForCharacter(character.getId())
                : null;

        CharacterSheetResult baseResult = toSheetResult(character, archetype, lineage, background, itemMap, featMap, classes);
        return new CharacterSheetResult(
                baseResult.id(),
                baseResult.userId(),
                baseResult.name(),
                baseResult.level(),
                baseResult.hitPointsCurrent(),
                baseResult.hitPointsMax(),
                baseResult.hitPointsTemp(),
                baseResult.armorClass(),
                baseResult.initiativeBonus(),
                baseResult.speed(),
                baseResult.proficiencyBonus(),
                baseResult.ruleset(),
                baseResult.abilityScoreMethod(),
                baseResult.hpCalculationMethod(),
                baseResult.hasPendingLevelChoices(),
                baseResult.notes(),
                baseResult.abilityScores(),
                baseResult.lineage(),
                baseResult.background(),
                baseResult.archetype(),
                baseResult.classProgressions(),
                baseResult.savingThrows(),
                baseResult.skills(),
                baseResult.experiencePoints(),
                baseResult.campaignId(),
                baseResult.inventory(),
                baseResult.feats(),
                baseResult.actions(),
                baseResult.currency(),
                baseResult.avatarUrl(),
                baseResult.classes(),
                baseResult.exhaustion(),
                baseResult.allowAbilityReroll(),
                baseResult.createdAt(),
                baseResult.updatedAt(),
                spellSlots,
                combatState,
                baseResult.carriedWeightKg(),
                baseResult.carryingCapacityKg(),
                baseResult.encumberedThresholdKg(),
                baseResult.heavilyEncumberedThresholdKg(),
                baseResult.encumbranceStatus(),
                baseResult.effectiveSpeed()
        );
    }

    private static final Map<String, String> SKILL_TO_ABILITY = new LinkedHashMap<>();

    static {
        SKILL_TO_ABILITY.put("Athletics", "STRENGTH");
        SKILL_TO_ABILITY.put("Acrobatics", "DEXTERITY");
        SKILL_TO_ABILITY.put("Sleight of Hand", "DEXTERITY");
        SKILL_TO_ABILITY.put("Stealth", "DEXTERITY");
        SKILL_TO_ABILITY.put("Arcana", "INTELLIGENCE");
        SKILL_TO_ABILITY.put("History", "INTELLIGENCE");
        SKILL_TO_ABILITY.put("Investigation", "INTELLIGENCE");
        SKILL_TO_ABILITY.put("Nature", "INTELLIGENCE");
        SKILL_TO_ABILITY.put("Religion", "INTELLIGENCE");
        SKILL_TO_ABILITY.put("Animal Handling", "WISDOM");
        SKILL_TO_ABILITY.put("Insight", "WISDOM");
        SKILL_TO_ABILITY.put("Medicine", "WISDOM");
        SKILL_TO_ABILITY.put("Perception", "WISDOM");
        SKILL_TO_ABILITY.put("Survival", "WISDOM");
        SKILL_TO_ABILITY.put("Deception", "CHARISMA");
        SKILL_TO_ABILITY.put("Intimidation", "CHARISMA");
        SKILL_TO_ABILITY.put("Performance", "CHARISMA");
        SKILL_TO_ABILITY.put("Persuasion", "CHARISMA");
    }



    public static CharacterSheetResult toSheetResult(
            PlayerCharacter character,
            Archetype archetype,
            Lineage lineage,
            Background background
    ) {
        return toSheetResult(character, archetype, lineage, background, Collections.emptyMap(), Collections.emptyMap());
    }

    public static CharacterSheetResult toSheetResult(
            PlayerCharacter character,
            Archetype archetype,
            Lineage lineage,
            Background background,
            Map<UUID, Item> itemMap,
            Map<UUID, Feat> featMap
    ) {
        return toSheetResult(character, archetype, lineage, background, itemMap, featMap, Collections.emptyList());
    }

    public static CharacterSheetResult toSheetResult(
            PlayerCharacter character,
            Archetype archetype,
            Lineage lineage,
            Background background,
            Map<UUID, Item> itemMap,
            Map<UUID, Feat> featMap,
            List<CharacterClassSummaryDto> classes
    ) {
        List<CharacterItemDto> inventory = new ArrayList<>();
        List<CharacterActionDto> actions = new ArrayList<>();
        ArmorMechanics equippedArmor = null;
        ArmorMechanics equippedShield = null;
        int passiveAcBonus = 0;
        int passiveSaveBonus = 0;

        int strBonus = 0;
        int dexBonus = 0;
        int conBonus = 0;
        int intBonus = 0;
        int wisBonus = 0;
        int chaBonus = 0;

        int strOverride = 0;
        int dexOverride = 0;
        int conOverride = 0;
        int intOverride = 0;
        int wisOverride = 0;
        int chaOverride = 0;

        List<WeaponItemEntry> equippedWeapons = new ArrayList<>();
        double carriedWeightKg = 0.0;

        for (CharacterItem charItem : character.getItems()) {
            Item item = itemMap.get(charItem.getItemId());
            CharacterItemDto itemDto = CharacterItemDto.fromDomain(charItem, item);
            inventory.add(itemDto);
            if (charItem.getQuantity() > 0) {
                int unequippedQty = charItem.isEquipped()
                        ? Math.max(0, charItem.getQuantity() - 1)
                        : charItem.getQuantity();
                carriedWeightKg += itemDto.weightKg() * unequippedQty;
            }

            if (item != null && charItem.isEquipped()) {
                if (item.getMechanicalProperties() instanceof ArmorMechanics arm) {
                    if (arm.armorCategory() == ArmorCategory.SHIELD) {
                        if (charItem.getEquippedSlot() == EquipmentSlot.LEFT_HAND || charItem.getEquippedSlot() == EquipmentSlot.RIGHT_HAND || charItem.getEquippedSlot() == null) {
                            equippedShield = arm;
                        }
                    } else {
                        if (charItem.getEquippedSlot() == EquipmentSlot.CHEST || charItem.getEquippedSlot() == null) {
                            equippedArmor = arm;
                        }
                    }
                } else if (item.getMechanicalProperties() instanceof WeaponMechanics wep) {
                    equippedWeapons.add(new WeaponItemEntry(charItem, item, wep));
                } else if (item.getMechanicalProperties() instanceof WondrousMechanics wond) {
                    boolean isActive = !item.isAttunement() || charItem.isAttuned();
                    if (isActive) {
                        passiveAcBonus += wond.acBonus();
                        passiveSaveBonus += wond.savingThrowBonus();
                        if (wond.abilityBonuses() != null) {
                            for (Map.Entry<String, Integer> entry : wond.abilityBonuses().entrySet()) {
                                String ab = Srd2014RulesEngine.normalizeAbility(entry.getKey());
                                int val = entry.getValue() != null ? entry.getValue() : 0;
                                switch (ab) {
                                    case "STRENGTH" -> strBonus += val;
                                    case "DEXTERITY" -> dexBonus += val;
                                    case "CONSTITUTION" -> conBonus += val;
                                    case "INTELLIGENCE" -> intBonus += val;
                                    case "WISDOM" -> wisBonus += val;
                                    case "CHARISMA" -> chaBonus += val;
                                }
                            }
                        }
                        if (wond.abilityOverrides() != null) {
                            for (Map.Entry<String, Integer> entry : wond.abilityOverrides().entrySet()) {
                                String ab = Srd2014RulesEngine.normalizeAbility(entry.getKey());
                                int val = entry.getValue() != null ? entry.getValue() : 0;
                                switch (ab) {
                                    case "STRENGTH" -> strOverride = Math.max(strOverride, val);
                                    case "DEXTERITY" -> dexOverride = Math.max(dexOverride, val);
                                    case "CONSTITUTION" -> conOverride = Math.max(conOverride, val);
                                    case "INTELLIGENCE" -> intOverride = Math.max(intOverride, val);
                                    case "WISDOM" -> wisOverride = Math.max(wisOverride, val);
                                    case "CHARISMA" -> chaOverride = Math.max(chaOverride, val);
                                }
                            }
                        }
                    }
                }
            }
        }

        AbilityScores baseScores = character.getAbilityScores();
        AbilityScores effectiveScores = baseScores;
        if (baseScores != null) {
            int effStr = Math.min(30, Math.max(1, Math.max(baseScores.getStrength() + strBonus, strOverride)));
            int effDex = Math.min(30, Math.max(1, Math.max(baseScores.getDexterity() + dexBonus, dexOverride)));
            int effCon = Math.min(30, Math.max(1, Math.max(baseScores.getConstitution() + conBonus, conOverride)));
            int effInt = Math.min(30, Math.max(1, Math.max(baseScores.getIntelligence() + intBonus, intOverride)));
            int effWis = Math.min(30, Math.max(1, Math.max(baseScores.getWisdom() + wisBonus, wisOverride)));
            int effCha = Math.min(30, Math.max(1, Math.max(baseScores.getCharisma() + chaBonus, chaOverride)));
            effectiveScores = new AbilityScores(effStr, effDex, effCon, effInt, effWis, effCha);
        }

        for (WeaponItemEntry wepEntry : equippedWeapons) {
            actions.add(buildWeaponAction(character, effectiveScores, wepEntry.item(), wepEntry.mechanics()));
            if (wepEntry.mechanics().actions() != null) {
                for (ItemGrantedAction granted : wepEntry.mechanics().actions()) {
                    String actionRange = (granted.range() != null && !granted.range().isBlank())
                            ? granted.range()
                            : wepEntry.mechanics().range();
                    Integer effectiveAtk = granted.attackBonus();
                    if (effectiveAtk == null && granted.attackRolls() != null && !granted.attackRolls().isEmpty()) {
                        effectiveAtk = granted.attackRolls().get(0).attackBonus();
                    }
                    Integer currentCharges = granted.maxCharges() != null
                            ? wepEntry.charItem().getChargeForAction(granted.name(), granted.maxCharges())
                            : null;
                    actions.add(new CharacterActionDto(
                            wepEntry.item().getId(),
                            granted.name(),
                            granted.actionType(),
                            "ITEM_ACTION",
                            effectiveAtk,
                            granted.damageRolls(),
                            null,
                            granted.description(),
                            currentCharges,
                            granted.maxCharges(),
                            actionRange,
                            granted.statusEffects(),
                            granted.attackRolls()
                    ));
                }
            }
        }

        Map<String, Integer> savingThrows = calculateSavingThrows(character, effectiveScores, archetype, passiveSaveBonus);
        Map<String, Integer> skills = calculateSkills(character, effectiveScores, background);

        List<CharacterFeatDto> feats = new ArrayList<>();
        boolean hasBarbUnarmored = false;
        boolean hasMonkUnarmored = false;

        for (CharacterFeat charFeat : character.getFeats()) {
            Feat feat = featMap.get(charFeat.getFeatId());

            Integer currentCharges = charFeat.getCurrentCharges();
            Integer maxCharges = charFeat.getMaxCharges();

            if (feat != null) {
                if (feat.getMechanicalEffects() != null) {
                    Integer computedMax = FeatChargeCalculator.calculateMaxCharges(
                            feat.getMechanicalEffects(),
                            effectiveScores,
                            character.getProficiencyBonus(),
                            character.getLevel()
                    );
                    if (computedMax != null) {
                        maxCharges = computedMax;
                    }
                }

                String normalized = feat.getName().toUpperCase();
                if (normalized.contains("DEFESA SEM ARMADURA") || normalized.contains("UNARMORED DEFENSE")) {
                    if (archetype != null && "BARBARIAN".equalsIgnoreCase(archetype.getName())) {
                        hasBarbUnarmored = true;
                    } else if (archetype != null && "MONK".equalsIgnoreCase(archetype.getName())) {
                        hasMonkUnarmored = true;
                    }
                }

                if (normalized.contains("FÔLEGO") || normalized.contains("FOLEGO") || normalized.contains("SECOND WIND")) {
                    if (maxCharges == null || maxCharges == 0) {
                        maxCharges = (character.getRuleset() == Ruleset.SRD_2024) ? 2 : 1;
                    }
                }

                if (maxCharges != null) {
                    if (currentCharges == null) {
                        currentCharges = maxCharges;
                    } else if (currentCharges > maxCharges) {
                        currentCharges = maxCharges;
                    }
                }
            }

            feats.add(CharacterFeatDto.fromDomain(charFeat, feat, currentCharges, maxCharges));

            if (feat != null) {
                String normalized = feat.getName().toUpperCase();

                if (normalized.contains("ATAQUE DESCUIDADO") || normalized.contains("RECKLESS ATTACK")) {
                    int strMod = effectiveScores != null ? effectiveScores.getStrengthModifier() : 0;
                    int attackBonus = strMod + character.getProficiencyBonus();
                    actions.add(new CharacterActionDto(
                            charFeat.getId(),
                            feat.getName(),
                            "SPECIAL",
                            "FEAT",
                            attackBonus,
                            List.of(new DamageRoll("2d20kh1", DamageType.FORCE)),
                            null,
                            feat.getDescription(),
                            currentCharges,
                            maxCharges
                    ));
                    continue;
                }
                if (feat.getMechanicalEffects() != null) {
                    passiveAcBonus += feat.getMechanicalEffects().acBonus();
                    if (feat.getMechanicalEffects().actionName() != null && !feat.getMechanicalEffects().actionName().isBlank()) {
                        String formula = feat.getMechanicalEffects().diceFormula();
                        boolean isHealing = normalized.contains("FÔLEGO")
                                || normalized.contains("FOLEGO")
                                || normalized.contains("WIND")
                                || normalized.contains("CURA")
                                || (feat.getDescription() != null && (
                                        feat.getDescription().toLowerCase().contains("recupera")
                                        || feat.getDescription().toLowerCase().contains("cura")
                                        || feat.getDescription().toLowerCase().contains("pv")));

                        if (normalized.contains("FÔLEGO") || normalized.contains("FOLEGO") || normalized.contains("SECOND WIND")) {
                            int fighterLevel = 1;
                            if (classes != null && !classes.isEmpty()) {
                                for (CharacterClassSummaryDto cls : classes) {
                                    String cName = cls.className() != null ? cls.className().toUpperCase() : "";
                                    if (cName.contains("FIGHTER") || cName.contains("GUERREIRO")) {
                                        fighterLevel = cls.classLevel();
                                        break;
                                    }
                                }
                            } else if (archetype != null && (archetype.getName().toUpperCase().contains("FIGHTER") || archetype.getName().toUpperCase().contains("GUERREIRO"))) {
                                fighterLevel = character.getLevel();
                            }
                            formula = "1d10+" + fighterLevel;
                            isHealing = true;
                        }

                        List<DamageRoll> damageRolls = List.of();
                        if (formula != null && !formula.isBlank()) {
                            DamageType dt = isHealing ? DamageType.HEALING : DamageType.FORCE;
                            damageRolls = List.of(new DamageRoll(formula, dt));
                        }

                        actions.add(new CharacterActionDto(
                                charFeat.getId(),
                                feat.getMechanicalEffects().actionName(),
                                feat.getMechanicalEffects().actionType() != null ? feat.getMechanicalEffects().actionType() : "ACTION",
                                "FEAT",
                                null,
                                damageRolls,
                                null,
                                feat.getDescription(),
                                currentCharges,
                                maxCharges
                        ));
                    }
                }
            }
        }

        RulesEngine engine = RulesEngine.forRuleset(character.getRuleset());
        int calculatedAc = engine.calculateArmorClass(
                effectiveScores.getDexterityModifier(),
                equippedArmor,
                equippedShield,
                passiveAcBonus,
                hasBarbUnarmored,
                effectiveScores.getConstitutionModifier(),
                hasMonkUnarmored,
                effectiveScores.getWisdomModifier()
        );

        int effectiveStr = effectiveScores != null ? effectiveScores.getStrength() : 10;
        String creatureSize = lineage != null && lineage.getSize() != null ? lineage.getSize() : "MEDIUM";
        EncumbranceProfile encumbrance = engine.calculateEncumbrance(effectiveStr, creatureSize, carriedWeightKg);
        int baseSpeed = character.getSpeed();
        int effectiveSpeed = encumbrance.status() == EncumbranceStatus.OVER_CAPACITY
                ? Math.min(baseSpeed, 5)
                : Math.max(0, baseSpeed - encumbrance.speedPenaltyFeet());

        return new CharacterSheetResult(
                character.getId(),
                character.getUserId(),
                character.getName(),
                character.getLevel(),
                character.getHitPointsCurrent(),
                character.getHitPointsMax(),
                character.getHitPointsTemp(),
                calculatedAc,
                character.getInitiativeBonus(),
                character.getSpeed(),
                character.getProficiencyBonus(),
                character.getRuleset(),
                character.getAbilityScoreMethod(),
                character.getHpCalculationMethod(),
                character.isHasPendingLevelChoices(),
                character.getNotes(),
                effectiveScores,
                lineage,
                background,
                archetype,
                character.getClassProgressions(),
                savingThrows,
                skills,
                character.getExperiencePoints(),
                character.getCampaignId(),
                inventory,
                feats,
                actions,
                CurrencyPouchDto.fromDomain(character.getCurrencyPouch()),
                character.getAvatarUrl(),
                classes,
                character.getExhaustion(),
                character.isAllowAbilityReroll(),
                character.getCreatedAt(),
                character.getUpdatedAt(),
                Collections.emptyList(),
                null,
                encumbrance.carriedWeightKg(),
                encumbrance.carryingCapacityKg(),
                encumbrance.encumberedThresholdKg(),
                encumbrance.heavilyEncumberedThresholdKg(),
                encumbrance.status().name(),
                effectiveSpeed
        );
    }

    private record WeaponItemEntry(CharacterItem charItem, Item item, WeaponMechanics mechanics) {
    }

    private static CharacterActionDto buildWeaponAction(PlayerCharacter character, AbilityScores effectiveScores, Item item, WeaponMechanics wep) {
        boolean isAmmunition = wep.properties() != null && wep.properties().contains(WeaponProperty.AMMUNITION);
        boolean isFinesse = wep.properties() != null && wep.properties().contains(WeaponProperty.FINESSE);
        int strMod = effectiveScores != null ? effectiveScores.getStrengthModifier() : 0;
        int dexMod = effectiveScores != null ? effectiveScores.getDexterityModifier() : 0;
        int attackMod = isAmmunition ? dexMod : (isFinesse ? Math.max(strMod, dexMod) : strMod);
        int attackBonus = attackMod + character.getProficiencyBonus() + wep.magicBonus();
        int damageBonus = attackMod + wep.magicBonus();
        String bonusSuffix = damageBonus > 0 ? "+" + damageBonus : (damageBonus < 0 ? String.valueOf(damageBonus) : "");

        List<DamageRoll> adjustedRolls = new ArrayList<>();
        if (wep.damageRolls() != null && !wep.damageRolls().isEmpty()) {
            boolean isFirst = true;
            for (DamageRoll roll : wep.damageRolls()) {
                if (isFirst) {
                    String baseFormula = roll.diceFormula();
                    String pureDice = TRAILING_DICE_MOD_PATTERN.matcher(baseFormula).replaceAll("").trim();
                    String fullFormula = pureDice + bonusSuffix;
                    adjustedRolls.add(new DamageRoll(fullFormula, roll.damageType(), roll.conditional(), roll.conditionNote()));
                    isFirst = false;
                } else {
                    adjustedRolls.add(roll);
                }
            }
        }

        String adjustedVersatile = wep.versatileDice();
        if (adjustedVersatile != null && !adjustedVersatile.isBlank()) {
            String pureVersatile = TRAILING_DICE_MOD_PATTERN.matcher(adjustedVersatile).replaceAll("").trim();
            adjustedVersatile = pureVersatile + bonusSuffix;
        }

        return new CharacterActionDto(
                item.getId(),
                item.getName(),
                "ACTION",
                "WEAPON",
                attackBonus,
                adjustedRolls,
                adjustedVersatile,
                item.getDescription(),
                null,
                null,
                wep.range(),
                Collections.emptyList()
        );
    }

    private static Map<String, Integer> calculateSavingThrows(PlayerCharacter character, AbilityScores scores, Archetype archetype, int passiveSaveBonus) {
        Map<String, Integer> result = new LinkedHashMap<>();
        int prof = character.getProficiencyBonus();

        Set<String> proficientAbilities = new HashSet<>();
        if (archetype != null && archetype.getSavingThrowProficiencies() != null) {
            proficientAbilities.addAll(
                    archetype.getSavingThrowProficiencies().stream()
                            .map(Srd2014RulesEngine::normalizeAbility)
                            .collect(Collectors.toSet())
            );
        }

        result.put("STRENGTH", scores.getStrengthModifier() + (proficientAbilities.contains("STRENGTH") ? prof : 0) + passiveSaveBonus);
        result.put("DEXTERITY", scores.getDexterityModifier() + (proficientAbilities.contains("DEXTERITY") ? prof : 0) + passiveSaveBonus);
        result.put("CONSTITUTION", scores.getConstitutionModifier() + (proficientAbilities.contains("CONSTITUTION") ? prof : 0) + passiveSaveBonus);
        result.put("INTELLIGENCE", scores.getIntelligenceModifier() + (proficientAbilities.contains("INTELLIGENCE") ? prof : 0) + passiveSaveBonus);
        result.put("WISDOM", scores.getWisdomModifier() + (proficientAbilities.contains("WISDOM") ? prof : 0) + passiveSaveBonus);
        result.put("CHARISMA", scores.getCharismaModifier() + (proficientAbilities.contains("CHARISMA") ? prof : 0) + passiveSaveBonus);

        return result;
    }

    private static Map<String, Integer> calculateSkills(PlayerCharacter character, AbilityScores scores, Background background) {
        Map<String, Integer> result = new LinkedHashMap<>();
        int prof = character.getProficiencyBonus();

        Set<String> characterSkills = new HashSet<>();
        if (character.getSkillProficiencies() != null) {
            characterSkills.addAll(character.getSkillProficiencies());
        }
        if (background != null && background.getSkillProficiencies() != null) {
            characterSkills.addAll(background.getSkillProficiencies());
        }

        for (Map.Entry<String, String> entry : SKILL_TO_ABILITY.entrySet()) {
            String skill = entry.getKey();
            String ability = entry.getValue();
            int abilityMod = getAbilityModifier(scores, ability);
            boolean isProf = characterSkills.contains(skill);
            result.put(skill, abilityMod + (isProf ? prof : 0));
        }

        return result;
    }

    private static int getAbilityModifier(AbilityScores scores, String ability) {
        return switch (ability) {
            case "STRENGTH" -> scores.getStrengthModifier();
            case "DEXTERITY" -> scores.getDexterityModifier();
            case "CONSTITUTION" -> scores.getConstitutionModifier();
            case "INTELLIGENCE" -> scores.getIntelligenceModifier();
            case "WISDOM" -> scores.getWisdomModifier();
            case "CHARISMA" -> scores.getCharismaModifier();
            default -> 0;
        };
    }
}
