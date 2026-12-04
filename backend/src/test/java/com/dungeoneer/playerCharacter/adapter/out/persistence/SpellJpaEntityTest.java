package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.playerCharacter.domain.model.SpellMechanics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SpellJpaEntityTest {

    @Test
    @DisplayName("deserializeMechanics handles null, blank, empty JSON, and malformed JSON safely")
    void shouldHandleEmptyAndMalformedJsonSafely() {
        assertThat(SpellJpaEntity.deserializeMechanics(null)).isEqualTo(SpellMechanics.empty());
        assertThat(SpellJpaEntity.deserializeMechanics("   ")).isEqualTo(SpellMechanics.empty());
        assertThat(SpellJpaEntity.deserializeMechanics("{}")).isEqualTo(SpellMechanics.empty());
        assertThat(SpellJpaEntity.deserializeMechanics("not-valid-json")).isEqualTo(SpellMechanics.empty());
    }

    @Test
    @DisplayName("deserializeMechanics normalizes legacy numeric diceType and ignores unknown fields")
    void shouldNormalizeLegacyNumericDiceTypeAndIgnoreUnknownFields() {
        String legacyJson = """
                {
                  "damageRolls": [
                    {
                      "diceCount": 3,
                      "diceType": 8,
                      "damageType": "FIRE",
                      "bonusModifier": 2,
                      "conditional": false,
                      "cantripScaling": false,
                      "upcastDicePerLevel": 1
                    }
                  ],
                  "unknownLegacyField": "ignored"
                }
                """;

        SpellMechanics mechanics = SpellJpaEntity.deserializeMechanics(legacyJson);

        assertThat(mechanics.attackType()).isEqualTo(SpellMechanics.AttackType.NONE);
        assertThat(mechanics.saveEffect()).isEqualTo(SpellMechanics.SaveEffect.NONE);
        assertThat(mechanics.damageRolls()).hasSize(1);
        assertThat(mechanics.damageRolls().get(0).diceCount()).isEqualTo(3);
        assertThat(mechanics.damageRolls().get(0).diceType()).isEqualTo("D8");
        assertThat(mechanics.damageRolls().get(0).damageType()).isEqualTo("FIRE");
        assertThat(mechanics.damageRolls().get(0).upcastDicePerLevel()).isEqualTo(1);
    }

    @Test
    @DisplayName("serializeMechanics and deserializeMechanics round-trip typed SpellMechanics")
    void shouldRoundTripSpellMechanics() {
        SpellMechanics original = new SpellMechanics(
                SpellMechanics.AttackType.RANGED_SPELL,
                "DEX",
                SpellMechanics.SaveEffect.HALF,
                List.of(new SpellMechanics.SpellDamageRoll(8, "D6", "FIRE", false, null, false, 1)),
                List.of(new SpellMechanics.SpellHealingRoll(2, "D8", 0, true, 2)),
                List.of(new SpellMechanics.SpellTempHpRoll(1, "D4", 4, false, 1)),
                "O dano aumenta em 1d6."
        );

        String json = SpellJpaEntity.serializeMechanics(original);
        SpellMechanics restored = SpellJpaEntity.deserializeMechanics(json);

        assertThat(restored).isEqualTo(original);
        assertThat(SpellJpaEntity.serializeMechanics(SpellMechanics.empty())).isEqualTo("{}");
    }
}
