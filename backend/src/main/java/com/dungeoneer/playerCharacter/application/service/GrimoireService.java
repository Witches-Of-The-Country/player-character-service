package com.dungeoneer.playerCharacter.application.service;

import com.dungeoneer.playerCharacter.adapter.out.persistence.*;
import com.dungeoneer.playerCharacter.application.dto.CharacterSpellDto;
import com.dungeoneer.playerCharacter.application.dto.CharacterSpellSlotDto;
import com.dungeoneer.playerCharacter.application.port.in.ManageGrimoireUseCase;
import com.dungeoneer.playerCharacter.domain.exception.ActionBlockedByStatusEffectException;
import com.dungeoneer.playerCharacter.domain.exception.CharacterNotFoundException;
import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;
import com.dungeoneer.playerCharacter.domain.exception.SpellSlotExhaustedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class GrimoireService implements ManageGrimoireUseCase {

    private final SpringDataPlayerCharacterRepository characterRepository;
    private final SpringDataSpellRepository spellRepository;
    private final SpringDataCharacterSpellRepository characterSpellRepository;
    private final SpringDataCharacterSpellSlotRepository spellSlotRepository;
    private final SpringDataCharacterStatusEffectRepository characterStatusEffectRepository;
    private final SpringDataStatusEffectRepository statusEffectRepository;

    public GrimoireService(
            SpringDataPlayerCharacterRepository characterRepository,
            SpringDataSpellRepository spellRepository,
            SpringDataCharacterSpellRepository characterSpellRepository,
            SpringDataCharacterSpellSlotRepository spellSlotRepository,
            SpringDataCharacterStatusEffectRepository characterStatusEffectRepository,
            SpringDataStatusEffectRepository statusEffectRepository
    ) {
        this.characterRepository = characterRepository;
        this.spellRepository = spellRepository;
        this.characterSpellRepository = characterSpellRepository;
        this.spellSlotRepository = spellSlotRepository;
        this.characterStatusEffectRepository = characterStatusEffectRepository;
        this.statusEffectRepository = statusEffectRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CharacterSpellDto> getCharacterSpells(UUID characterId, UUID userId) {
        requireOwnedCharacter(characterId, userId);
        List<CharacterSpellJpaEntity> entries = characterSpellRepository.findByCharacterId(characterId);
        Map<UUID, SpellJpaEntity> spellsById = spellRepository.findAllById(
                entries.stream().map(CharacterSpellJpaEntity::getSpellId).toList()
        ).stream().collect(Collectors.toMap(SpellJpaEntity::getId, Function.identity()));

        return entries.stream()
                .map(entry -> toDto(entry, spellsById.get(entry.getSpellId())))
                .toList();
    }

    @Override
    @Transactional
    public CharacterSpellDto addSpell(UUID characterId, UUID userId, AddSpellCommand command) {
        requireOwnedCharacter(characterId, userId);
        SpellJpaEntity spell = spellRepository.findById(command.spellId())
                .orElseThrow(() -> new CharacterValidationException("Spell not found: " + command.spellId()));

        CharacterSpellJpaEntity entity = new CharacterSpellJpaEntity();
        entity.setCharacterId(characterId);
        entity.setSpellId(spell.getId());
        entity.setSourceType(command.sourceType() != null ? command.sourceType() : "CLASS");
        entity.setSourceId(command.sourceId());
        entity.setCastingMode(command.castingMode() != null ? command.castingMode() : "PREPARED");
        entity.setSpellcastingAbility(command.spellcastingAbility());
        entity.setPrepared(command.isPrepared());
        entity.setFreeCastsMax(command.freeCastsMax());
        entity.setFreeCastsRemaining(command.freeCastsMax());
        entity.setResetOn(command.resetOn());
        entity.setNotes(command.notes());

        CharacterSpellJpaEntity saved = characterSpellRepository.save(entity);
        return toDto(saved, spell);
    }

    @Override
    @Transactional
    public CharacterSpellDto setSpellPrepared(UUID characterId, UUID userId, UUID entryId, boolean prepared) {
        requireOwnedCharacter(characterId, userId);
        CharacterSpellJpaEntity entry = characterSpellRepository.findByIdAndCharacterId(entryId, characterId)
                .orElseThrow(() -> new CharacterNotFoundException("Character spell entry not found: " + entryId));
        entry.setPrepared(prepared);
        CharacterSpellJpaEntity saved = characterSpellRepository.save(entry);
        SpellJpaEntity spell = spellRepository.findById(saved.getSpellId()).orElse(null);
        return toDto(saved, spell);
    }

    @Override
    @Transactional
    public void removeSpell(UUID characterId, UUID userId, UUID entryId) {
        requireOwnedCharacter(characterId, userId);
        CharacterSpellJpaEntity entry = characterSpellRepository.findByIdAndCharacterId(entryId, characterId)
                .orElseThrow(() -> new CharacterNotFoundException("Character spell entry not found: " + entryId));
        characterSpellRepository.delete(entry);
    }

    @Override
    @Transactional
    public void castSpell(UUID characterId, UUID userId, UUID entryId, CastSpellCommand command) {
        PlayerCharacterJpaEntity character = requireOwnedCharacter(characterId, userId);

        if (!command.overrideStatusBlock()) {
            List<CharacterStatusEffectJpaEntity> activeEffects =
                    characterStatusEffectRepository.findByCharacterIdOrderByAppliedAtAsc(characterId);
            if (!activeEffects.isEmpty()) {
                List<UUID> effectIds = activeEffects.stream().map(CharacterStatusEffectJpaEntity::getStatusEffectId).toList();
                boolean blocked = statusEffectRepository.findAllById(effectIds).stream()
                        .anyMatch(StatusEffectJpaEntity::isBlocksActions);
                if (blocked) {
                    throw new ActionBlockedByStatusEffectException("Character cannot cast spells while afflicted by an action-blocking status effect.");
                }
            }
        }

        CharacterSpellJpaEntity entry = characterSpellRepository.findByIdAndCharacterId(entryId, characterId)
                .orElseThrow(() -> new CharacterNotFoundException("Character spell entry not found: " + entryId));
        SpellJpaEntity spell = spellRepository.findById(entry.getSpellId())
                .orElseThrow(() -> new CharacterValidationException("Spell not found: " + entry.getSpellId()));

        if (spell.getLevel() > 0 && !command.isRitual()) {
            if (command.useFreeCast()) {
                Integer remaining = entry.getFreeCastsRemaining();
                if (remaining == null || remaining <= 0) {
                    throw new SpellSlotExhaustedException("No free casts remaining for spell: " + spell.getName());
                }
                entry.setFreeCastsRemaining(remaining - 1);
                characterSpellRepository.save(entry);
            } else {
                String slotType = command.slotType() != null ? command.slotType() : "STANDARD";
                int targetLevel = command.slotLevel() != null ? command.slotLevel() : spell.getLevel();
                if (targetLevel < spell.getLevel()) {
                    throw new CharacterValidationException("Cannot cast a level " + spell.getLevel() + " spell using a level " + targetLevel + " slot.");
                }
                CharacterSpellSlotJpaEntity slot = spellSlotRepository
                        .findByCharacterIdAndSlotTypeAndSpellLevel(characterId, slotType, targetLevel)
                        .orElseThrow(() -> new SpellSlotExhaustedException("No " + slotType + " spell slots configured for level " + targetLevel));
                if (slot.getSlotsUsed() >= slot.getSlotsMax()) {
                    throw new SpellSlotExhaustedException("No remaining " + slotType + " spell slots at level " + targetLevel);
                }
                slot.setSlotsUsed(slot.getSlotsUsed() + 1);
                spellSlotRepository.save(slot);
            }
        }

        if (spell.getDuration() != null && spell.getDuration().toLowerCase().contains("concentra")) {
            character.setConcentratingSpellId(spell.getId());
            characterRepository.save(character);
        }
    }

    @Override
    @Transactional
    public CharacterSpellSlotDto updateSpellSlot(UUID characterId, UUID userId, UpdateSpellSlotCommand command) {
        requireOwnedCharacter(characterId, userId);
        String slotType = command.slotType() != null ? command.slotType() : "STANDARD";
        CharacterSpellSlotJpaEntity slot = spellSlotRepository
                .findByCharacterIdAndSlotTypeAndSpellLevel(characterId, slotType, command.spellLevel())
                .orElseGet(() -> {
                    CharacterSpellSlotJpaEntity created = new CharacterSpellSlotJpaEntity();
                    created.setCharacterId(characterId);
                    created.setSlotType(slotType);
                    created.setSpellLevel(command.spellLevel());
                    return created;
                });

        if (command.slotsMax() != null) {
            slot.setSlotsMax(Math.max(0, command.slotsMax()));
        }
        if (command.slotsUsed() != null) {
            slot.setSlotsUsed(Math.max(0, Math.min(slot.getSlotsMax(), command.slotsUsed())));
        }
        if (command.isManualOverride() != null) {
            slot.setManualOverride(command.isManualOverride());
        }

        CharacterSpellSlotJpaEntity saved = spellSlotRepository.save(slot);
        return new CharacterSpellSlotDto(
                saved.getId(),
                saved.getSlotType(),
                saved.getSpellLevel(),
                saved.getSlotsMax(),
                saved.getSlotsUsed(),
                Math.max(0, saved.getSlotsMax() - saved.getSlotsUsed()),
                saved.isManualOverride()
        );
    }

    @Override
    @Transactional
    public void breakConcentration(UUID characterId, UUID userId) {
        PlayerCharacterJpaEntity character = requireOwnedCharacter(characterId, userId);
        character.setConcentratingSpellId(null);
        characterRepository.save(character);
    }

    private PlayerCharacterJpaEntity requireOwnedCharacter(UUID characterId, UUID userId) {
        return characterRepository.findByIdAndUserId(characterId, userId)
                .orElseThrow(() -> new CharacterNotFoundException("Character not found: " + characterId));
    }

    private CharacterSpellDto toDto(CharacterSpellJpaEntity entry, SpellJpaEntity spell) {
        return new CharacterSpellDto(
                entry.getId(),
                entry.getSpellId(),
                spell != null ? spell.getName() : "Unknown",
                spell != null ? spell.getNameEn() : "Unknown",
                spell != null ? spell.getLevel() : 0,
                spell != null ? spell.getSchool() : "",
                spell != null ? spell.getCastingTime() : "",
                spell != null ? spell.getRangeArea() : "",
                spell != null ? spell.getComponents() : "",
                spell != null ? spell.getDuration() : "",
                spell != null ? spell.getDescription() : "",
                entry.getSourceType(),
                entry.getSourceId(),
                entry.getCastingMode(),
                entry.getSpellcastingAbility(),
                entry.isPrepared(),
                entry.getFreeCastsMax(),
                entry.getFreeCastsRemaining(),
                entry.getResetOn(),
                entry.getNotes()
        );
    }
}
