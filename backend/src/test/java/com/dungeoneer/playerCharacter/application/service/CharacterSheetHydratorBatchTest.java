package com.dungeoneer.playerCharacter.application.service;

import com.dungeoneer.playerCharacter.application.dto.CharacterSheetResult;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
import com.dungeoneer.playerCharacter.domain.model.AbilityScoreMethod;
import com.dungeoneer.playerCharacter.domain.model.AbilityScores;
import com.dungeoneer.playerCharacter.domain.model.Archetype;
import com.dungeoneer.playerCharacter.domain.model.CharacterFeat;
import com.dungeoneer.playerCharacter.domain.model.CharacterItem;
import com.dungeoneer.playerCharacter.domain.model.ClassProgression;
import com.dungeoneer.playerCharacter.domain.model.CurrencyPouch;
import com.dungeoneer.playerCharacter.domain.model.EquipmentSlot;
import com.dungeoneer.playerCharacter.domain.model.Feat;
import com.dungeoneer.playerCharacter.domain.model.FeatType;
import com.dungeoneer.playerCharacter.domain.model.HitDiceEnum;
import com.dungeoneer.playerCharacter.domain.model.HpCalculationMethod;
import com.dungeoneer.playerCharacter.domain.model.Item;
import com.dungeoneer.playerCharacter.domain.model.MechanicalEffects;
import com.dungeoneer.playerCharacter.domain.model.PlayerCharacter;
import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.playerCharacter.domain.model.SpellPreparationType;
import com.dungeoneer.playerCharacter.domain.model.SpellcastingType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CharacterSheetHydratorBatchTest {

    @Mock
    private ReferenceDataRepository referenceDataRepository;

    @Test
    @DisplayName("Hydrator resolves items, feats, and archetypes in batch instead of N+1 queries")
    void shouldResolveReferencesInBatch() {
        UUID charId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID archId = UUID.randomUUID();
        UUID itemId1 = UUID.randomUUID();
        UUID itemId2 = UUID.randomUUID();
        UUID featId1 = UUID.randomUUID();

        Archetype fighter = new Archetype(
                archId, "Fighter", HitDiceEnum.D10, "STRENGTH",
                List.of("STRENGTH", "CONSTITUTION"), List.of(), List.of(),
                SpellcastingType.NONE, null, Ruleset.SRD_2014, "SRD", null, 3, SpellPreparationType.NONE
        );
        Item sword = new Item(
                itemId1, Ruleset.SRD_2014, "longsword", "Longsword", "Espada Longa",
                "WEAPON", "Arma", "COMMON", false, "15 gp", "1.5 kg", "", "SRD", null, null
        );
        Item shield = new Item(
                itemId2, Ruleset.SRD_2014, "shield", "Shield", "Escudo",
                "ARMOR", "Armadura", "COMMON", false, "10 gp", "3.0 kg", "", "SRD", null, null
        );
        Feat feat = new Feat(
                featId1, Ruleset.SRD_2014, "alert", "Alert", "Alerta",
                "Initiative bonus", "Initiative bonus", "SRD", null, FeatType.ORIGIN, MechanicalEffects.empty()
        );

        when(referenceDataRepository.findArchetypesByIds(any())).thenReturn(Map.of(archId, fighter));
        when(referenceDataRepository.findItemsByIds(any())).thenReturn(Map.of(itemId1, sword, itemId2, shield));
        when(referenceDataRepository.findFeatsByIds(any())).thenReturn(Map.of(featId1, feat));
        when(referenceDataRepository.findLineageById(any())).thenReturn(Optional.empty());
        when(referenceDataRepository.findBackgroundById(any())).thenReturn(Optional.empty());

        PlayerCharacter character = new PlayerCharacter(
                charId, "Thorin", 1, 12, 12, 0, 10, 0, 9, 2,
                Ruleset.SRD_2014, AbilityScoreMethod.STANDARD_ARRAY,
                UUID.randomUUID(), UUID.randomUUID(), userId,
                new AbilityScores(16, 12, 14, 10, 10, 8),
                "", HpCalculationMethod.MAX, false,
                List.of(new ClassProgression(UUID.randomUUID(), charId, archId, null, 1, 0)),
                List.of(), 0, null,
                List.of(
                        new CharacterItem(UUID.randomUUID(), charId, itemId1, 1, true, false, EquipmentSlot.RIGHT_HAND),
                        new CharacterItem(UUID.randomUUID(), charId, itemId2, 1, true, false, EquipmentSlot.LEFT_HAND)
                ),
                List.of(new CharacterFeat(UUID.randomUUID(), charId, featId1, 1, null, null, null)),
                CurrencyPouch.empty(), null, 0, false, Instant.now(), Instant.now()
        );

        CharacterSheetHydrator hydrator = new CharacterSheetHydrator(referenceDataRepository);
        CharacterSheetResult result = hydrator.hydrate(character, List.of());

        assertThat(result.inventory()).hasSize(2);
        assertThat(result.feats()).hasSize(1);
        verify(referenceDataRepository, times(1)).findItemsByIds(any());
        verify(referenceDataRepository, times(1)).findFeatsByIds(any());
        verify(referenceDataRepository, times(1)).findArchetypesByIds(any());
        verify(referenceDataRepository, never()).findItemById(any());
        verify(referenceDataRepository, never()).findFeatById(any());
        verify(referenceDataRepository, never()).findArchetypeById(any());
    }

    @Test
    @DisplayName("ReferenceBatchHelper returns empty map for empty IDs without calling repository")
    void shouldGuardEmptyCollections() {
        Map<UUID, Item> resolved = ReferenceBatchHelper.resolve(
                List.of(),
                referenceDataRepository::findItemsByIds,
                referenceDataRepository::findItemById
        );

        assertThat(resolved).isEmpty();
        verify(referenceDataRepository, never()).findItemsByIds(any());
        verify(referenceDataRepository, never()).findItemById(any());
    }
}
