package com.dungeoneer.playerCharacter.domain.model;

import java.util.UUID;

/**
 * A spell entry in a character's Grimoire.
 */
public record CharacterSpell(
        UUID id,
        UUID characterId,
        UUID spellId,
        SpellSourceType sourceType,
        UUID sourceId,
        CastingMode castingMode,
        String spellcastingAbility,
        boolean isPrepared,
        Integer freeCastsMax,
        Integer freeCastsRemaining,
        ResetSchedule resetOn,
        String notes
) {
    public enum SpellSourceType {
        CLASS,
        SUBCLASS_OATH_DOMAIN,
        FEAT,
        LINEAGE,
        ITEM,
        CUSTOM
    }

    public enum CastingMode {
        PREPARED,
        SPELLBOOK,
        KNOWN,
        ALWAYS_PREPARED,
        INNATE
    }

    public enum ResetSchedule {
        SHORT_REST,
        LONG_REST
    }

    public boolean isReadyToCast() {
        return isPrepared
                || castingMode == CastingMode.KNOWN
                || castingMode == CastingMode.ALWAYS_PREPARED
                || castingMode == CastingMode.INNATE;
    }

    public CharacterSpell withPrepared(boolean prepared) {
        return new CharacterSpell(
                id, characterId, spellId, sourceType, sourceId, castingMode,
                spellcastingAbility, prepared, freeCastsMax, freeCastsRemaining, resetOn, notes
        );
    }

    public CharacterSpell consumeFreeCast() {
        if (freeCastsRemaining == null || freeCastsRemaining <= 0) {
            return this;
        }
        return new CharacterSpell(
                id, characterId, spellId, sourceType, sourceId, castingMode,
                spellcastingAbility, isPrepared, freeCastsMax, freeCastsRemaining - 1, resetOn, notes
        );
    }

    public CharacterSpell restoreFreeCasts() {
        if (freeCastsMax == null) {
            return this;
        }
        return new CharacterSpell(
                id, characterId, spellId, sourceType, sourceId, castingMode,
                spellcastingAbility, isPrepared, freeCastsMax, freeCastsMax, resetOn, notes
        );
    }
}
