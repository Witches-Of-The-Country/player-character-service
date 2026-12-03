package com.dungeoneer.playerCharacter.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Active status effect applied to a PlayerCharacter.
 */
public record CharacterStatusEffect(
        UUID id,
        UUID characterId,
        UUID statusEffectId,
        UUID sourceSpellId,
        String sourceName,
        Integer remainingRounds,
        Instant appliedAt
) {
    /**
     * Returns a copy with remainingRounds decremented by 1, or null if indefinite.
     */
    public CharacterStatusEffect tickRound() {
        if (remainingRounds == null) {
            return this;
        }
        return new CharacterStatusEffect(
                id,
                characterId,
                statusEffectId,
                sourceSpellId,
                sourceName,
                Math.max(0, remainingRounds - 1),
                appliedAt
        );
    }

    public boolean isExpired() {
        return remainingRounds != null && remainingRounds <= 0;
    }
}
