package com.dungeoneer.playerCharacter.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EncumbranceCalculationTest {

    @Test
    @DisplayName("TE-03: ItemWeightParser handles PT-BR kg, lb, dash, blank, null, and negative strings safely")
    void itemWeightParserHandlesAllFormats() {
        assertThat(ItemWeightParser.parseToKg("2,5 kg")).isEqualTo(2.5);
        assertThat(ItemWeightParser.parseToKg("1.25 kg")).isEqualTo(1.25);
        assertThat(ItemWeightParser.parseToKg("10 lb")).isEqualTo(5.0);
        assertThat(ItemWeightParser.parseToKg("3 lbs")).isEqualTo(1.5);
        assertThat(ItemWeightParser.parseToKg("—")).isEqualTo(0.0);
        assertThat(ItemWeightParser.parseToKg("")).isEqualTo(0.0);
        assertThat(ItemWeightParser.parseToKg(null)).isEqualTo(0.0);
        assertThat(ItemWeightParser.parseToKg("-5 kg")).isEqualTo(0.0);
    }

    @Test
    @DisplayName("TR-04: Srd2014RulesEngine applies Variant Encumbrance thresholds and speed penalties in kg")
    void srd2014VariantEncumbranceThresholds() {
        RulesEngine engine = RulesEngine.forRuleset(Ruleset.SRD_2014);

        // STR 10, MEDIUM -> thresholds: 25.0 kg, 50.0 kg, 75.0 kg
        EncumbranceProfile normal = engine.calculateEncumbrance(10, "MEDIUM", 25.0);
        assertThat(normal.status()).isEqualTo(EncumbranceStatus.NORMAL);
        assertThat(normal.speedPenaltyFeet()).isEqualTo(0);
        assertThat(normal.carryingCapacityKg()).isEqualTo(75.0);
        assertThat(normal.encumberedThresholdKg()).isEqualTo(25.0);
        assertThat(normal.heavilyEncumberedThresholdKg()).isEqualTo(50.0);

        EncumbranceProfile encumbered = engine.calculateEncumbrance(10, "MEDIUM", 25.5);
        assertThat(encumbered.status()).isEqualTo(EncumbranceStatus.ENCUMBERED);
        assertThat(encumbered.speedPenaltyFeet()).isEqualTo(10);

        EncumbranceProfile heavily = engine.calculateEncumbrance(10, "MEDIUM", 55.0);
        assertThat(heavily.status()).isEqualTo(EncumbranceStatus.HEAVILY_ENCUMBERED);
        assertThat(heavily.speedPenaltyFeet()).isEqualTo(20);

        EncumbranceProfile over = engine.calculateEncumbrance(10, "MEDIUM", 76.0);
        assertThat(over.status()).isEqualTo(EncumbranceStatus.OVER_CAPACITY);
    }

    @Test
    @DisplayName("TR-04: Srd2024RulesEngine uses standard Carrying Capacity (7.5x STR x size) without variant thresholds")
    void srd2024StandardCarryingCapacity() {
        RulesEngine engine = RulesEngine.forRuleset(Ruleset.SRD_2024);

        // STR 10, MEDIUM -> 75.0 kg max; 30 kg is NORMAL
        EncumbranceProfile normal = engine.calculateEncumbrance(10, "MEDIUM", 30.0);
        assertThat(normal.status()).isEqualTo(EncumbranceStatus.NORMAL);
        assertThat(normal.speedPenaltyFeet()).isEqualTo(0);
        assertThat(normal.carryingCapacityKg()).isEqualTo(75.0);
        assertThat(normal.encumberedThresholdKg()).isNull();
        assertThat(normal.heavilyEncumberedThresholdKg()).isNull();

        // STR 10, LARGE (x2) -> 150.0 kg max
        EncumbranceProfile largeNormal = engine.calculateEncumbrance(10, "LARGE", 140.0);
        assertThat(largeNormal.carryingCapacityKg()).isEqualTo(150.0);
        assertThat(largeNormal.status()).isEqualTo(EncumbranceStatus.NORMAL);

        // STR 10, TINY (x0.5) -> 37.5 kg max
        EncumbranceProfile tinyOver = engine.calculateEncumbrance(10, "TINY", 40.0);
        assertThat(tinyOver.carryingCapacityKg()).isEqualTo(37.5);
        assertThat(tinyOver.status()).isEqualTo(EncumbranceStatus.OVER_CAPACITY);
    }
}
