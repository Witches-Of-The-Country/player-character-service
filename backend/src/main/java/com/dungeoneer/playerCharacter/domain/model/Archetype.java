package com.dungeoneer.playerCharacter.domain.model;

import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;

import com.dungeoneer.tavern.domain.model.ModerationStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class Archetype implements HomebrewGoverned {

    private final UUID id;
    private final String name;
    private final HitDiceEnum hitDice;
    private final String primaryAbility;
    private final List<String> savingThrowProficiencies;
    private final List<String> armorProficiencies;
    private final List<String> weaponProficiencies;
    private final SpellcastingType spellcastingType;
    private final String spellcastingAbility;
    private final Ruleset ruleset;
    private final String source;
    private final UUID ownerId;
    private final int subclassLevel;
    private final SpellPreparationType spellPreparationType;
    private final UUID tavernId;
    private final ModerationStatus moderationStatus;
    private final String moduleTag;
    private final Instant deletedAt;

    public Archetype(
            UUID id,
            String name,
            HitDiceEnum hitDice,
            String primaryAbility,
            List<String> savingThrowProficiencies,
            List<String> armorProficiencies,
            List<String> weaponProficiencies,
            SpellcastingType spellcastingType,
            String spellcastingAbility,
            Ruleset ruleset,
            String source,
            UUID ownerId,
            int subclassLevel,
            SpellPreparationType spellPreparationType,
            UUID tavernId,
            ModerationStatus moderationStatus,
            String moduleTag,
            Instant deletedAt
    ) {
        if (id == null) {
            throw new CharacterValidationException("Archetype id cannot be null");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new CharacterValidationException("Archetype name cannot be blank");
        }
        if (hitDice == null) {
            throw new CharacterValidationException("Hit dice cannot be null");
        }
        if (primaryAbility == null || primaryAbility.trim().isEmpty()) {
            throw new CharacterValidationException("Primary ability cannot be blank");
        }
        if (savingThrowProficiencies == null) {
            throw new CharacterValidationException("Saving throw proficiencies cannot be null");
        }
        if (spellcastingType == null) {
            throw new CharacterValidationException("Spellcasting type cannot be null");
        }
        if (ruleset == null) {
            throw new CharacterValidationException("Ruleset cannot be null");
        }
        if (subclassLevel < 1 || subclassLevel > 20) {
            throw new CharacterValidationException("Subclass level must be between 1 and 20. Provided: " + subclassLevel);
        }

        this.id = id;
        this.name = name.trim();
        this.hitDice = hitDice;
        this.primaryAbility = primaryAbility.trim();
        this.savingThrowProficiencies = Collections.unmodifiableList(new ArrayList<>(savingThrowProficiencies));
        this.armorProficiencies = Collections.unmodifiableList(
                armorProficiencies != null ? new ArrayList<>(armorProficiencies) : Collections.emptyList()
        );
        this.weaponProficiencies = Collections.unmodifiableList(
                weaponProficiencies != null ? new ArrayList<>(weaponProficiencies) : Collections.emptyList()
        );
        this.spellcastingType = spellcastingType;
        this.spellcastingAbility = spellcastingAbility != null && !spellcastingAbility.trim().isEmpty()
                ? spellcastingAbility.trim()
                : null;
        this.ruleset = ruleset;
        this.source = source != null && !source.trim().isEmpty() ? source.trim() : "SRD";
        this.ownerId = ownerId;
        this.subclassLevel = subclassLevel;
        this.spellPreparationType = spellPreparationType != null ? spellPreparationType : SpellPreparationType.NONE;
        this.tavernId = tavernId;
        this.moderationStatus = moderationStatus;
        this.moduleTag = moduleTag;
        this.deletedAt = deletedAt;
    }

    public Archetype(
            UUID id,
            String name,
            HitDiceEnum hitDice,
            String primaryAbility,
            List<String> savingThrowProficiencies,
            List<String> armorProficiencies,
            List<String> weaponProficiencies,
            SpellcastingType spellcastingType,
            String spellcastingAbility,
            Ruleset ruleset,
            String source,
            UUID ownerId,
            int subclassLevel,
            SpellPreparationType spellPreparationType
    ) {
        this(id, name, hitDice, primaryAbility, savingThrowProficiencies, armorProficiencies, weaponProficiencies,
                spellcastingType, spellcastingAbility, ruleset, source, ownerId, subclassLevel, spellPreparationType,
                null, null, null, null);
    }

    public Archetype(
            UUID id,
            String name,
            HitDiceEnum hitDice,
            String primaryAbility,
            List<String> savingThrowProficiencies,
            List<String> armorProficiencies,
            List<String> weaponProficiencies,
            SpellcastingType spellcastingType,
            String spellcastingAbility,
            Ruleset ruleset,
            String source,
            UUID ownerId,
            int subclassLevel
    ) {
        this(
                id,
                name,
                hitDice,
                primaryAbility,
                savingThrowProficiencies,
                armorProficiencies,
                weaponProficiencies,
                spellcastingType,
                spellcastingAbility,
                ruleset,
                source,
                ownerId,
                subclassLevel,
                SpellPreparationType.NONE
        );
    }

    // Overload for backwards compatibility
    public Archetype(
            UUID id,
            String name,
            HitDiceEnum hitDice,
            String primaryAbility,
            List<String> savingThrowProficiencies,
            List<String> armorProficiencies,
            List<String> weaponProficiencies,
            SpellcastingType spellcastingType,
            String spellcastingAbility,
            Ruleset ruleset,
            String source,
            UUID ownerId
    ) {
        this(
                id,
                name,
                hitDice,
                primaryAbility,
                savingThrowProficiencies,
                armorProficiencies,
                weaponProficiencies,
                spellcastingType,
                spellcastingAbility,
                ruleset,
                source,
                ownerId,
                ruleset == Ruleset.SRD_2024 ? 3 : defaultSubclassLevel2014(name)
        );
    }

    private static int defaultSubclassLevel2014(String className) {
        if (className == null) return 3;
        String normalized = className.trim().toUpperCase();
        return switch (normalized) {
            case "CLERIC", "SORCERER", "WARLOCK" -> 1;
            case "DRUID", "WIZARD" -> 2;
            default -> 3;
        };
    }

    public boolean isAsiLevel(int classLevel) {
        String normalized = name.trim().toUpperCase();
        if ("FIGHTER".equals(normalized) || "GUERREIRO".equals(normalized)) {
            return Set.of(4, 6, 8, 12, 14, 16, 19).contains(classLevel);
        }
        if ("ROGUE".equals(normalized) || "LADINO".equals(normalized)) {
            return Set.of(4, 8, 10, 12, 16, 19).contains(classLevel);
        }
        return Set.of(4, 8, 12, 16, 19).contains(classLevel);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public HitDiceEnum getHitDice() {
        return hitDice;
    }

    public String getPrimaryAbility() {
        return primaryAbility;
    }

    public List<String> getSavingThrowProficiencies() {
        return savingThrowProficiencies;
    }

    public List<String> getArmorProficiencies() {
        return armorProficiencies;
    }

    public List<String> getWeaponProficiencies() {
        return weaponProficiencies;
    }

    public SpellcastingType getSpellcastingType() {
        return spellcastingType;
    }

    public String getSpellcastingAbility() {
        return spellcastingAbility;
    }

    public Ruleset getRuleset() {
        return ruleset;
    }

    public String getSource() {
        return source;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public int getSubclassLevel() {
        return subclassLevel;
    }

    public SpellPreparationType getSpellPreparationType() {
        return spellPreparationType;
    }

    @Override
    public UUID getTavernId() {
        return tavernId;
    }

    @Override
    public ModerationStatus getModerationStatus() {
        return moderationStatus;
    }

    @Override
    public String getModuleTag() {
        return moduleTag;
    }

    @Override
    public Instant getDeletedAt() {
        return deletedAt;
    }
}
