package com.dungeoneer.playerCharacter.application.service;

import com.dungeoneer.playerCharacter.adapter.out.persistence.CharacterSpellSlotJpaEntity;
import com.dungeoneer.playerCharacter.adapter.out.persistence.SpringDataCharacterSpellSlotRepository;
import com.dungeoneer.playerCharacter.application.dto.CharacterSpellSlotDto;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
import com.dungeoneer.playerCharacter.domain.model.Archetype;
import com.dungeoneer.playerCharacter.domain.model.ClassProgression;
import com.dungeoneer.playerCharacter.domain.model.PlayerCharacter;
import com.dungeoneer.playerCharacter.domain.model.RulesEngine;
import com.dungeoneer.playerCharacter.domain.model.SpellcastingType;
import com.dungeoneer.playerCharacter.domain.model.Subclass;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Synchronizes Standard and Warlock Pact Magic spell slots from a character's class/subclass progressions.
 * Strictly preserves manual house-rule overrides (isManualOverride = true).
 */
@Service
@Transactional
public class SpellSlotSyncService {

    private static final String SLOT_STANDARD = "STANDARD";
    private static final String SLOT_PACT = "PACT";

    private final ReferenceDataRepository referenceDataRepository;
    private final SpringDataCharacterSpellSlotRepository spellSlotRepository;

    public SpellSlotSyncService(
            ReferenceDataRepository referenceDataRepository,
            SpringDataCharacterSpellSlotRepository spellSlotRepository
    ) {
        this.referenceDataRepository = referenceDataRepository;
        this.spellSlotRepository = spellSlotRepository;
    }

    public List<CharacterSpellSlotDto> syncSlotsIfEmpty(PlayerCharacter character) {
        if (character == null || character.getId() == null) {
            return List.of();
        }
        List<CharacterSpellSlotJpaEntity> existing =
                spellSlotRepository.findByCharacterIdOrderBySlotTypeAscSpellLevelAsc(character.getId());
        if (!existing.isEmpty()) {
            return existing.stream().map(this::toDto).toList();
        }
        return syncSlotsInternal(character, existing, true);
    }

    public List<CharacterSpellSlotDto> resetSlots(PlayerCharacter character) {
        if (character == null || character.getId() == null) {
            return List.of();
        }
        spellSlotRepository.deleteByCharacterId(character.getId());
        spellSlotRepository.flush();
        return syncSlots(character);
    }

    public List<CharacterSpellSlotDto> syncSlots(PlayerCharacter character) {
        if (character == null || character.getId() == null) {
            return List.of();
        }
        List<CharacterSpellSlotJpaEntity> existing =
                spellSlotRepository.findByCharacterIdOrderBySlotTypeAscSpellLevelAsc(character.getId());
        return syncSlotsInternal(character, existing, false);
    }

    private List<CharacterSpellSlotDto> syncSlotsInternal(
            PlayerCharacter character,
            List<CharacterSpellSlotJpaEntity> existing,
            boolean skipIfNonCaster
    ) {
        UUID characterId = character.getId();
        RulesEngine rulesEngine = RulesEngine.forRuleset(character.getRuleset());

        List<UUID> archetypeIds = character.getClassProgressions().stream()
                .map(ClassProgression::getArchetypeId)
                .toList();
        List<UUID> subclassIds = character.getClassProgressions().stream()
                .map(ClassProgression::getSubclassId)
                .toList();
        Map<UUID, Archetype> archetypeMap = ReferenceBatchHelper.resolve(
                archetypeIds, referenceDataRepository::findArchetypesByIds, referenceDataRepository::findArchetypeById);
        Map<UUID, Subclass> subclassMap = ReferenceBatchHelper.resolve(
                subclassIds, referenceDataRepository::findSubclassesByIds, referenceDataRepository::findSubclassById);

        List<RulesEngine.CasterProgression> casterProgressions = new ArrayList<>();
        int warlockLevel = 0;

        for (ClassProgression cp : character.getClassProgressions()) {
            SpellcastingType effectiveType = resolveEffectiveSpellcastingType(cp, archetypeMap, subclassMap);
            if (effectiveType == SpellcastingType.PACT) {
                warlockLevel += cp.getClassLevel();
            } else if (effectiveType != SpellcastingType.NONE) {
                casterProgressions.add(new RulesEngine.CasterProgression(effectiveType, cp.getClassLevel()));
            }
        }

        if (skipIfNonCaster && casterProgressions.isEmpty() && warlockLevel == 0) {
            return List.of();
        }

        Map<Integer, Integer> expectedStandard = rulesEngine.calculateStandardSpellSlots(casterProgressions);
        RulesEngine.PactSlotProgression expectedPact = rulesEngine.calculatePactMagicSlots(warlockLevel);

        Map<String, CharacterSpellSlotJpaEntity> existingByKey = new HashMap<>();
        List<CharacterSpellSlotJpaEntity> existingPactRows = new ArrayList<>();
        for (CharacterSpellSlotJpaEntity row : existing) {
            existingByKey.put(row.getSlotType() + ":" + row.getSpellLevel(), row);
            if (SLOT_PACT.equals(row.getSlotType())) {
                existingPactRows.add(row);
            }
        }

        List<CharacterSpellSlotJpaEntity> toSave = new ArrayList<>();
        List<CharacterSpellSlotJpaEntity> toDelete = new ArrayList<>();

        for (int lvl = 1; lvl <= 9; lvl++) {
            CharacterSpellSlotJpaEntity row = existingByKey.get(SLOT_STANDARD + ":" + lvl);
            int expMax = expectedStandard.getOrDefault(lvl, 0);

            if (row != null && row.isManualOverride()) {
                if (row.getSlotsUsed() > row.getSlotsMax()) {
                    row.setSlotsUsed(row.getSlotsMax());
                    toSave.add(row);
                }
            } else if (expMax > 0) {
                if (row == null) {
                    row = new CharacterSpellSlotJpaEntity();
                    row.setCharacterId(characterId);
                    row.setSlotType(SLOT_STANDARD);
                    row.setSpellLevel(lvl);
                    row.setSlotsUsed(0);
                    row.setManualOverride(false);
                }
                row.setSlotsMax(expMax);
                row.setSlotsUsed(Math.min(row.getSlotsUsed(), expMax));
                toSave.add(row);
            } else if (row != null) {
                toDelete.add(row);
            }
        }

        boolean pactHandled = false;
        for (CharacterSpellSlotJpaEntity pactRow : existingPactRows) {
            if (pactRow.isManualOverride()) {
                if (pactRow.getSlotsUsed() > pactRow.getSlotsMax()) {
                    pactRow.setSlotsUsed(pactRow.getSlotsMax());
                    toSave.add(pactRow);
                }
                if (expectedPact != null && pactRow.getSpellLevel() == expectedPact.slotLevel()) {
                    pactHandled = true;
                }
            } else if (expectedPact != null && expectedPact.slotCount() > 0 && pactRow.getSpellLevel() == expectedPact.slotLevel()) {
                pactRow.setSlotsMax(expectedPact.slotCount());
                pactRow.setSlotsUsed(Math.min(pactRow.getSlotsUsed(), expectedPact.slotCount()));
                toSave.add(pactRow);
                pactHandled = true;
            } else {
                toDelete.add(pactRow);
            }
        }

        if (!pactHandled && expectedPact != null && expectedPact.slotCount() > 0) {
            CharacterSpellSlotJpaEntity pactRow = new CharacterSpellSlotJpaEntity();
            pactRow.setCharacterId(characterId);
            pactRow.setSlotType(SLOT_PACT);
            pactRow.setSpellLevel(expectedPact.slotLevel());
            pactRow.setSlotsMax(expectedPact.slotCount());
            pactRow.setSlotsUsed(0);
            pactRow.setManualOverride(false);
            toSave.add(pactRow);
        }

        if (!toDelete.isEmpty()) {
            spellSlotRepository.deleteAll(toDelete);
        }
        if (!toSave.isEmpty()) {
            spellSlotRepository.saveAll(toSave);
        }

        return spellSlotRepository.findByCharacterIdOrderBySlotTypeAscSpellLevelAsc(characterId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    public boolean hasAnySpellcastingClass(PlayerCharacter character) {
        if (character == null) {
            return false;
        }
        for (ClassProgression cp : character.getClassProgressions()) {
            if (resolveEffectiveSpellcastingType(cp) != SpellcastingType.NONE) {
                return true;
            }
        }
        return false;
    }

    private SpellcastingType resolveEffectiveSpellcastingType(
            ClassProgression cp,
            Map<UUID, Archetype> archetypeMap,
            Map<UUID, Subclass> subclassMap
    ) {
        if (cp == null) {
            return SpellcastingType.NONE;
        }
        if (cp.getSubclassId() != null) {
            Subclass sc = subclassMap.get(cp.getSubclassId());
            if (sc != null && sc.getSpellcastingType() != null && sc.getSpellcastingType() != SpellcastingType.NONE) {
                return sc.getSpellcastingType();
            }
        }
        if (cp.getArchetypeId() != null) {
            Archetype arch = archetypeMap.get(cp.getArchetypeId());
            if (arch != null && arch.getSpellcastingType() != null) {
                return arch.getSpellcastingType();
            }
        }
        return SpellcastingType.NONE;
    }

    public SpellcastingType resolveEffectiveSpellcastingType(ClassProgression cp) {
        if (cp == null) {
            return SpellcastingType.NONE;
        }
        if (cp.getSubclassId() != null) {
            Subclass sc = referenceDataRepository.findSubclassById(cp.getSubclassId()).orElse(null);
            if (sc != null && sc.getSpellcastingType() != null && sc.getSpellcastingType() != SpellcastingType.NONE) {
                return sc.getSpellcastingType();
            }
        }
        if (cp.getArchetypeId() != null) {
            Archetype arch = referenceDataRepository.findArchetypeById(cp.getArchetypeId()).orElse(null);
            if (arch != null && arch.getSpellcastingType() != null) {
                return arch.getSpellcastingType();
            }
        }
        return SpellcastingType.NONE;
    }

    private CharacterSpellSlotDto toDto(CharacterSpellSlotJpaEntity e) {
        return new CharacterSpellSlotDto(
                e.getId(),
                e.getSlotType(),
                e.getSpellLevel(),
                e.getSlotsMax(),
                e.getSlotsUsed(),
                Math.max(0, e.getSlotsMax() - e.getSlotsUsed()),
                e.isManualOverride()
        );
    }
}
