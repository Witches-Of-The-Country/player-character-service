package com.dungeoneer.playerCharacter.application.port.in;

import com.dungeoneer.playerCharacter.application.dto.CharacterStatusEffectDto;
import com.dungeoneer.playerCharacter.application.dto.CombatStateDto;

import java.util.UUID;

public interface ManageStatusEffectsUseCase {

    record ApplyStatusEffectCommand(
            UUID statusEffectId,
            UUID sourceSpellId,
            String sourceName,
            Integer remainingRounds
    ) {}

    CharacterStatusEffectDto applyStatusEffect(UUID characterId, UUID userId, ApplyStatusEffectCommand command);

    void removeStatusEffect(UUID characterId, UUID userId, UUID entryId);

    CombatStateDto tickRound(UUID characterId, UUID userId);
}
