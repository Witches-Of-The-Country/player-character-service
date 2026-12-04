package com.dungeoneer.playerCharacter.application.dto;

import java.util.UUID;

public record CharacterSpellSlotDto(
        UUID id,
        String slotType,
        int spellLevel,
        int slotsMax,
        int slotsUsed,
        int slotsRemaining,
        boolean isManualOverride
) {}
