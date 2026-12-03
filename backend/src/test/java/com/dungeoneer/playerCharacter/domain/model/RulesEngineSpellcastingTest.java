package com.dungeoneer.playerCharacter.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RulesEngineSpellcastingTest {

    private final RulesEngine srd2014 = new Srd2014RulesEngine();
    private final RulesEngine srd2024 = new Srd2024RulesEngine();

    @Test
    void shouldCalculateSingleClassAndMulticlassStandardSlots() {
        Map<Integer, Integer> wizard5 = srd2014.calculateStandardSpellSlots(
                List.of(new RulesEngine.CasterProgression(SpellcastingType.FULL, 5))
        );
        assertEquals(Map.of(1, 4, 2, 3, 3, 2), wizard5);

        // Paladin 5 (half=2) + Wizard 3 (full=3) => effective level 5
        Map<Integer, Integer> multiclass = srd2014.calculateStandardSpellSlots(
                List.of(
                        new RulesEngine.CasterProgression(SpellcastingType.HALF, 5),
                        new RulesEngine.CasterProgression(SpellcastingType.FULL, 3)
                )
        );
        assertEquals(Map.of(1, 4, 2, 3, 3, 2), multiclass);

        // Eldritch Knight 6 (third=2)
        Map<Integer, Integer> thirdCaster = srd2014.calculateStandardSpellSlots(
                List.of(new RulesEngine.CasterProgression(SpellcastingType.THIRD, 6))
        );
        assertEquals(Map.of(1, 3), thirdCaster);
    }

    @Test
    void shouldCalculate2024Level1HalfCasterSlots() {
        Map<Integer, Integer> paladin1 = srd2024.calculateStandardSpellSlots(
                List.of(new RulesEngine.CasterProgression(SpellcastingType.HALF, 1))
        );
        assertEquals(Map.of(1, 2), paladin1);

        // Paladin 1 + Fighter 1 (NONE) -> NONE must be ignored so Paladin 1 rounds up to 2x 1st-level slots
        Map<Integer, Integer> paladin1Fighter1 = srd2024.calculateStandardSpellSlots(
                List.of(
                        new RulesEngine.CasterProgression(SpellcastingType.HALF, 1),
                        new RulesEngine.CasterProgression(SpellcastingType.NONE, 1)
                )
        );
        assertEquals(Map.of(1, 2), paladin1Fighter1);

        // Paladin 1 + Warlock 1 (PACT) -> PACT must be ignored for Standard slots
        Map<Integer, Integer> paladin1Warlock1 = srd2024.calculateStandardSpellSlots(
                List.of(
                        new RulesEngine.CasterProgression(SpellcastingType.HALF, 1),
                        new RulesEngine.CasterProgression(SpellcastingType.PACT, 1)
                )
        );
        assertEquals(Map.of(1, 2), paladin1Warlock1);
    }

    @Test
    void shouldCalculateWarlockPactMagicSlots() {
        assertEquals(new RulesEngine.PactSlotProgression(1, 1), srd2014.calculatePactMagicSlots(1));
        assertEquals(new RulesEngine.PactSlotProgression(2, 3), srd2014.calculatePactMagicSlots(5));
        assertEquals(new RulesEngine.PactSlotProgression(3, 5), srd2014.calculatePactMagicSlots(11));
        assertEquals(new RulesEngine.PactSlotProgression(4, 5), srd2014.calculatePactMagicSlots(17));
    }

    @Test
    void shouldScaleCantripsAndUpcastSpells() {
        assertEquals(1, srd2014.calculateCantripDiceCount(1, 1));
        assertEquals(2, srd2014.calculateCantripDiceCount(1, 5));
        assertEquals(3, srd2014.calculateCantripDiceCount(1, 11));
        assertEquals(4, srd2014.calculateCantripDiceCount(1, 17));

        // Fireball 8d6 at level 3, upcast to 5 (+1d6/level) -> 10d6
        assertEquals(10, srd2014.calculateUpcastDiceCount(8, 3, 5, 1));
    }

    @Test
    void shouldComputeCombatStateAndTickStatusEffects() {
        UUID spellId = UUID.randomUUID();
        StatusEffect paralyzed = new StatusEffect(
                UUID.randomUUID(), "SRD_2014", "paralyzed", "Paralyzed", "Paralisado",
                "desc", true, true, true, true, true, Map.of(), "SRD", null
        );
        CombatState state = CombatState.fromEffects(spellId, List.of(paralyzed));
        assertFalse(state.canAct());
        assertFalse(state.canMove());
        assertFalse(state.canReact());
        assertTrue(state.shouldSkipTurn());

        CharacterStatusEffect timed = new CharacterStatusEffect(
                UUID.randomUUID(), UUID.randomUUID(), paralyzed.id(), spellId, "Hold Person", 1, Instant.now()
        );
        assertFalse(timed.isExpired());
        assertTrue(timed.tickRound().isExpired());
    }
}
