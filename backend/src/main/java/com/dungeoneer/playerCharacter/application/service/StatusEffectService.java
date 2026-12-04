package com.dungeoneer.playerCharacter.application.service;

import com.dungeoneer.playerCharacter.adapter.out.persistence.*;
import com.dungeoneer.playerCharacter.application.dto.CharacterStatusEffectDto;
import com.dungeoneer.playerCharacter.application.dto.CombatStateDto;
import com.dungeoneer.playerCharacter.application.port.in.ManageStatusEffectsUseCase;
import com.dungeoneer.playerCharacter.domain.exception.CharacterNotFoundException;
import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;
import com.dungeoneer.tavern.application.service.TavernHomebrewAuthorizationHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StatusEffectService implements ManageStatusEffectsUseCase {

    private final SpringDataPlayerCharacterRepository characterRepository;
    private final SpringDataStatusEffectRepository statusEffectRepository;
    private final SpringDataCharacterStatusEffectRepository characterStatusEffectRepository;
    private final TavernHomebrewAuthorizationHelper tavernAuth;

    @Autowired
    public StatusEffectService(
            SpringDataPlayerCharacterRepository characterRepository,
            SpringDataStatusEffectRepository statusEffectRepository,
            SpringDataCharacterStatusEffectRepository characterStatusEffectRepository,
            TavernHomebrewAuthorizationHelper tavernAuth
    ) {
        this.characterRepository = characterRepository;
        this.statusEffectRepository = statusEffectRepository;
        this.characterStatusEffectRepository = characterStatusEffectRepository;
        this.tavernAuth = tavernAuth;
    }

    public StatusEffectService(
            SpringDataPlayerCharacterRepository characterRepository,
            SpringDataStatusEffectRepository statusEffectRepository,
            SpringDataCharacterStatusEffectRepository characterStatusEffectRepository
    ) {
        this(characterRepository, statusEffectRepository, characterStatusEffectRepository, null);
    }

    @Override
    @Transactional
    public CharacterStatusEffectDto applyStatusEffect(UUID characterId, UUID userId, ApplyStatusEffectCommand command) {
        PlayerCharacterJpaEntity character = requireOwnedCharacter(characterId, userId);
        StatusEffectJpaEntity effect = statusEffectRepository.findById(command.statusEffectId())
                .orElseThrow(() -> new CharacterValidationException("StatusEffect not found: " + command.statusEffectId()));
        boolean isHomebrew = "HOMEBREW".equalsIgnoreCase(effect.getRuleset()) || "HOMEBREW".equalsIgnoreCase(effect.getSource());
        HomebrewAttachmentGuard.validateFields(effect.getTavernId(), userId, isHomebrew, effect.getModerationStatus(), effect.getDeletedAt(), tavernAuth);

        CharacterStatusEffectJpaEntity entity = new CharacterStatusEffectJpaEntity();
        entity.setCharacterId(characterId);
        entity.setStatusEffectId(effect.getId());
        entity.setSourceSpellId(command.sourceSpellId());
        entity.setSourceName(command.sourceName());
        entity.setRemainingRounds(command.remainingRounds());

        CharacterStatusEffectJpaEntity saved = characterStatusEffectRepository.save(entity);

        if (effect.isBreaksConcentration() && character.getConcentratingSpellId() != null) {
            character.setConcentratingSpellId(null);
            characterRepository.save(character);
        }

        return toDto(saved, effect);
    }

    @Override
    @Transactional
    public void removeStatusEffect(UUID characterId, UUID userId, UUID entryId) {
        requireOwnedCharacter(characterId, userId);
        CharacterStatusEffectJpaEntity entry = characterStatusEffectRepository.findByIdAndCharacterId(entryId, characterId)
                .orElseThrow(() -> new CharacterNotFoundException("Character status effect not found: " + entryId));
        characterStatusEffectRepository.delete(entry);
    }

    @Override
    @Transactional
    public CombatStateDto tickRound(UUID characterId, UUID userId) {
        PlayerCharacterJpaEntity character = requireOwnedCharacter(characterId, userId);
        List<CharacterStatusEffectJpaEntity> entries = characterStatusEffectRepository.findByCharacterIdOrderByAppliedAtAsc(characterId);

        List<CharacterStatusEffectJpaEntity> remaining = new ArrayList<>();
        for (CharacterStatusEffectJpaEntity entry : entries) {
            if (entry.getRemainingRounds() == null) {
                remaining.add(entry);
                continue;
            }
            int next = entry.getRemainingRounds() - 1;
            if (next <= 0) {
                characterStatusEffectRepository.delete(entry);
            } else {
                entry.setRemainingRounds(next);
                remaining.add(characterStatusEffectRepository.save(entry));
            }
        }

        return computeCombatState(character.getConcentratingSpellId(), remaining);
    }

    @Transactional(readOnly = true)
    public CombatStateDto computeCombatStateForCharacter(UUID characterId) {
        if (characterId == null) {
            return null;
        }
        UUID concentratingSpellId = characterRepository.findConcentratingSpellIdById(characterId)
                .orElse(null);
        return computeCombatStateForCharacter(characterId, concentratingSpellId);
    }

    @Transactional(readOnly = true)
    public CombatStateDto computeCombatStateForCharacter(UUID characterId, UUID concentratingSpellId) {
        if (characterId == null) {
            return null;
        }
        List<CharacterStatusEffectJpaEntity> entries =
                characterStatusEffectRepository.findByCharacterIdOrderByAppliedAtAsc(characterId);
        return computeCombatState(concentratingSpellId, entries);
    }

    public CombatStateDto computeCombatState(UUID concentratingSpellId, List<CharacterStatusEffectJpaEntity> activeEntries) {
        if (activeEntries == null || activeEntries.isEmpty()) {
            return new CombatStateDto(true, true, true, false, concentratingSpellId, List.of());
        }
        Map<UUID, StatusEffectJpaEntity> effectsById = statusEffectRepository.findAllById(
                activeEntries.stream().map(CharacterStatusEffectJpaEntity::getStatusEffectId).toList()
        ).stream().collect(Collectors.toMap(StatusEffectJpaEntity::getId, Function.identity()));

        List<CharacterStatusEffectDto> dtos = activeEntries.stream()
                .map(e -> toDto(e, effectsById.get(e.getStatusEffectId())))
                .toList();

        boolean blocksActions = dtos.stream().anyMatch(CharacterStatusEffectDto::blocksActions);
        boolean blocksMovement = dtos.stream().anyMatch(CharacterStatusEffectDto::blocksMovement);
        boolean blocksReactions = dtos.stream().anyMatch(CharacterStatusEffectDto::blocksReactions);
        boolean skipsTurn = dtos.stream().anyMatch(CharacterStatusEffectDto::skipsTurn);

        return new CombatStateDto(
                !blocksActions,
                !blocksMovement,
                !blocksReactions,
                skipsTurn,
                concentratingSpellId,
                dtos
        );
    }

    private PlayerCharacterJpaEntity requireOwnedCharacter(UUID characterId, UUID userId) {
        return characterRepository.findByIdAndUserId(characterId, userId)
                .orElseThrow(() -> new CharacterNotFoundException("Character not found: " + characterId));
    }

    private CharacterStatusEffectDto toDto(CharacterStatusEffectJpaEntity entry, StatusEffectJpaEntity effect) {
        return new CharacterStatusEffectDto(
                entry.getId(),
                entry.getStatusEffectId(),
                effect != null ? effect.getSlug() : "",
                effect != null ? effect.getName() : "Unknown",
                effect != null ? effect.getNameEn() : "Unknown",
                effect != null && effect.isSkipsTurn(),
                effect != null && effect.isBlocksActions(),
                effect != null && effect.isBlocksReactions(),
                effect != null && effect.isBlocksMovement(),
                effect != null && effect.isBreaksConcentration(),
                entry.getSourceSpellId(),
                entry.getSourceName(),
                entry.getRemainingRounds(),
                entry.getAppliedAt()
        );
    }
}
