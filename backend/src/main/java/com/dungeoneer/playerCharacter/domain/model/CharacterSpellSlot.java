package com.dungeoneer.playerCharacter.domain.model;

import java.util.UUID;

/**
 * Character spell slot pool entry (Standard or Pact Magic).
 */
public record CharacterSpellSlot(
        UUID id,
        UUID characterId,
        SlotType slotType,
        int spellLevel,
        int slotsMax,
        int slotsUsed,
        boolean isManualOverride
) {
    public enum SlotType {
        STANDARD,
        PACT
    }

    public int slotsRemaining() {
        return Math.max(0, slotsMax - slotsUsed);
    }

    public CharacterSpellSlot consumeOne() {
        return new CharacterSpellSlot(
                id, characterId, slotType, spellLevel, slotsMax, Math.min(slotsMax, slotsUsed + 1), isManualOverride
        );
    }

    public CharacterSpellSlot restoreAll() {
        return new CharacterSpellSlot(
                id, characterId, slotType, spellLevel, slotsMax, 0, isManualOverride
        );
    }
}
