package com.dungeoneer.playerCharacter.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * Computed combat-readiness summary for Initiative & Combat Order integration.
 */
public record CombatState(
        boolean canAct,
        boolean canMove,
        boolean canReact,
        boolean shouldSkipTurn,
        UUID concentratingSpellId,
        List<StatusEffect> activeEffects
) {
    public CombatState {
        activeEffects = activeEffects == null ? List.of() : List.copyOf(activeEffects);
    }

    public static CombatState fromEffects(UUID concentratingSpellId, List<StatusEffect> effects) {
        if (effects == null || effects.isEmpty()) {
            return new CombatState(true, true, true, false, concentratingSpellId, List.of());
        }
        boolean blocksActions = effects.stream().anyMatch(StatusEffect::blocksActions);
        boolean blocksMovement = effects.stream().anyMatch(StatusEffect::blocksMovement);
        boolean blocksReactions = effects.stream().anyMatch(StatusEffect::blocksReactions);
        boolean skipsTurn = effects.stream().anyMatch(StatusEffect::skipsTurn);
        return new CombatState(
                !blocksActions,
                !blocksMovement,
                !blocksReactions,
                skipsTurn,
                concentratingSpellId,
                effects
        );
    }
}
