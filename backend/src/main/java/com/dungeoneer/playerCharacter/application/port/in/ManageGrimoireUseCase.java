package com.dungeoneer.playerCharacter.application.port.in;

import com.dungeoneer.playerCharacter.application.dto.CharacterSpellDto;
import com.dungeoneer.playerCharacter.application.dto.CharacterSpellSlotDto;

import java.util.List;
import java.util.UUID;

public interface ManageGrimoireUseCase {

    record AddSpellCommand(
            UUID spellId,
            String sourceType,
            UUID sourceId,
            String castingMode,
            String spellcastingAbility,
            boolean isPrepared,
            Integer freeCastsMax,
            String resetOn,
            String notes
    ) {}

    record CastSpellCommand(
            Integer slotLevel,
            String slotType,
            boolean useFreeCast,
            boolean isRitual,
            boolean overrideStatusBlock
    ) {}

    record UpdateSpellSlotCommand(
            String slotType,
            int spellLevel,
            Integer slotsUsed,
            Integer slotsMax,
            Boolean isManualOverride
    ) {}

    List<CharacterSpellDto> getCharacterSpells(UUID characterId, UUID userId);

    CharacterSpellDto addSpell(UUID characterId, UUID userId, AddSpellCommand command);

    CharacterSpellDto setSpellPrepared(UUID characterId, UUID userId, UUID entryId, boolean prepared);

    void removeSpell(UUID characterId, UUID userId, UUID entryId);

    void castSpell(UUID characterId, UUID userId, UUID entryId, CastSpellCommand command);

    CharacterSpellSlotDto updateSpellSlot(UUID characterId, UUID userId, UpdateSpellSlotCommand command);

    default List<CharacterSpellSlotDto> getSpellSlots(UUID characterId, UUID userId) {
        return List.of();
    }

    default List<CharacterSpellSlotDto> resetSpellSlots(UUID characterId, UUID userId) {
        return List.of();
    }

    void breakConcentration(UUID characterId, UUID userId);
}
