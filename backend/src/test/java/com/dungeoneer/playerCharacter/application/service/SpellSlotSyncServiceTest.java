package com.dungeoneer.playerCharacter.application.service;

import com.dungeoneer.playerCharacter.adapter.out.persistence.CharacterSpellSlotJpaEntity;
import com.dungeoneer.playerCharacter.adapter.out.persistence.SpringDataCharacterSpellSlotRepository;
import com.dungeoneer.playerCharacter.application.dto.CharacterSpellSlotDto;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
import com.dungeoneer.playerCharacter.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SpellSlotSyncServiceTest {

    @Mock
    private ReferenceDataRepository referenceDataRepository;

    @Mock
    private SpringDataCharacterSpellSlotRepository spellSlotRepository;

    private SpellSlotSyncService syncService;

    private final UUID userId = UUID.randomUUID();
    private final UUID characterId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        syncService = new SpellSlotSyncService(referenceDataRepository, spellSlotRepository);
    }

    private PlayerCharacter buildCharacter(List<ClassProgression> progressions) {
        int totalLevel = progressions.stream().mapToInt(ClassProgression::getClassLevel).sum();
        UUID archId = progressions.get(0).getArchetypeId();
        return new PlayerCharacter(
                characterId,
                "Test Caster",
                totalLevel,
                20,
                20,
                0,
                14,
                2,
                30,
                2,
                Ruleset.SRD_2014,
                AbilityScoreMethod.STANDARD_ARRAY,
                UUID.randomUUID(),
                UUID.randomUUID(),
                archId,
                new AbilityScores(10, 14, 14, 16, 12, 10),
                null,
                HpCalculationMethod.MAX,
                false,
                progressions,
                List.of(),
                0,
                null,
                List.of(),
                List.of(),
                CurrencyPouch.empty(),
                null,
                0,
                false,
                Instant.now(),
                Instant.now()
        );
    }

    private Archetype buildArchetype(UUID id, String name, SpellcastingType type) {
        return new Archetype(
                id,
                name,
                HitDiceEnum.D8,
                "INT",
                List.of(),
                List.of(),
                List.of(),
                type,
                "INT",
                Ruleset.SRD_2014,
                "SRD",
                null,
                3,
                SpellPreparationType.PREPARED
        );
    }

    @Test
    @DisplayName("Wizard 3 syncs 4x1st and 2x2nd STANDARD slots and 0 PACT slots")
    void shouldSyncWizard3StandardSlots() {
        UUID wizId = UUID.randomUUID();
        when(referenceDataRepository.findArchetypeById(wizId))
                .thenReturn(Optional.of(buildArchetype(wizId, "Wizard", SpellcastingType.FULL)));
        when(spellSlotRepository.findByCharacterIdOrderBySlotTypeAscSpellLevelAsc(characterId))
                .thenReturn(List.of());

        PlayerCharacter wizard = buildCharacter(List.of(
                new ClassProgression(UUID.randomUUID(), characterId, wizId, null, 3, 0)
        ));

        syncService.syncSlots(wizard);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CharacterSpellSlotJpaEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(spellSlotRepository).saveAll(captor.capture());
        List<CharacterSpellSlotJpaEntity> saved = captor.getValue();
        assertThat(saved).hasSize(2);
        assertThat(saved).allMatch(s -> "STANDARD".equals(s.getSlotType()));
        assertThat(saved).anyMatch(s -> s.getSpellLevel() == 1 && s.getSlotsMax() == 4);
        assertThat(saved).anyMatch(s -> s.getSpellLevel() == 2 && s.getSlotsMax() == 2);
    }

    @Test
    @DisplayName("Warlock 3 syncs 2x2nd PACT slots and 0 STANDARD slots")
    void shouldSyncWarlock3PactSlots() {
        UUID lockId = UUID.randomUUID();
        when(referenceDataRepository.findArchetypeById(lockId))
                .thenReturn(Optional.of(buildArchetype(lockId, "Warlock", SpellcastingType.PACT)));
        when(spellSlotRepository.findByCharacterIdOrderBySlotTypeAscSpellLevelAsc(characterId))
                .thenReturn(List.of());

        PlayerCharacter warlock = buildCharacter(List.of(
                new ClassProgression(UUID.randomUUID(), characterId, lockId, null, 3, 0)
        ));

        syncService.syncSlots(warlock);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CharacterSpellSlotJpaEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(spellSlotRepository).saveAll(captor.capture());
        List<CharacterSpellSlotJpaEntity> saved = captor.getValue();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getSlotType()).isEqualTo("PACT");
        assertThat(saved.get(0).getSpellLevel()).isEqualTo(2);
        assertThat(saved.get(0).getSlotsMax()).isEqualTo(2);
    }

    @Test
    @DisplayName("Fighter 3 Eldritch Knight resolves THIRD spellcasting from subclass and syncs 2x1st slots")
    void shouldSyncThirdCasterFromSubclass() {
        UUID fighterId = UUID.randomUUID();
        UUID ekId = UUID.randomUUID();
        when(referenceDataRepository.findSubclassById(ekId))
                .thenReturn(Optional.of(new Subclass(ekId, fighterId, Ruleset.SRD_2014, "eldritch-knight-2014",
                        "Eldritch Knight", "Cavaleiro Arcano", "desc", "SRD", null,
                        SpellcastingType.THIRD, "INT", SpellPreparationType.KNOWN)));
        when(spellSlotRepository.findByCharacterIdOrderBySlotTypeAscSpellLevelAsc(characterId))
                .thenReturn(List.of());

        PlayerCharacter fighter = buildCharacter(List.of(
                new ClassProgression(UUID.randomUUID(), characterId, fighterId, ekId, 3, 0)
        ));

        syncService.syncSlots(fighter);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CharacterSpellSlotJpaEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(spellSlotRepository).saveAll(captor.capture());
        List<CharacterSpellSlotJpaEntity> saved = captor.getValue();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getSlotType()).isEqualTo("STANDARD");
        assertThat(saved.get(0).getSpellLevel()).isEqualTo(1);
        assertThat(saved.get(0).getSlotsMax()).isEqualTo(2);
    }

    @Test
    @DisplayName("syncSlots preserves manual override rows and resetSlots clears overrides")
    void shouldPreserveManualOverridesAndResetOnDemand() {
        UUID wizId = UUID.randomUUID();
        when(referenceDataRepository.findArchetypeById(wizId))
                .thenReturn(Optional.of(buildArchetype(wizId, "Wizard", SpellcastingType.FULL)));

        CharacterSpellSlotJpaEntity overrideSlot = new CharacterSpellSlotJpaEntity();
        overrideSlot.setId(UUID.randomUUID());
        overrideSlot.setCharacterId(characterId);
        overrideSlot.setSlotType("STANDARD");
        overrideSlot.setSpellLevel(1);
        overrideSlot.setSlotsMax(7);
        overrideSlot.setSlotsUsed(2);
        overrideSlot.setManualOverride(true);

        when(spellSlotRepository.findByCharacterIdOrderBySlotTypeAscSpellLevelAsc(characterId))
                .thenReturn(List.of(overrideSlot));

        PlayerCharacter wizard = buildCharacter(List.of(
                new ClassProgression(UUID.randomUUID(), characterId, wizId, null, 1, 0)
        ));

        List<CharacterSpellSlotDto> result = syncService.syncSlots(wizard);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).slotsMax()).isEqualTo(7);
        assertThat(result.get(0).isManualOverride()).isTrue();

        syncService.resetSlots(wizard);
        verify(spellSlotRepository).deleteByCharacterId(characterId);
        verify(spellSlotRepository).flush();
    }
}
