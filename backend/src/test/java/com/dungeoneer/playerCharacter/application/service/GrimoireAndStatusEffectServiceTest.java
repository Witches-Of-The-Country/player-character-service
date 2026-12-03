package com.dungeoneer.playerCharacter.application.service;

import com.dungeoneer.playerCharacter.adapter.out.persistence.*;
import com.dungeoneer.playerCharacter.application.dto.CombatStateDto;
import com.dungeoneer.playerCharacter.application.dto.SpellStatusEffectDto;
import com.dungeoneer.playerCharacter.application.port.in.ManageGrimoireUseCase;
import com.dungeoneer.playerCharacter.application.port.in.ManageStatusEffectsUseCase;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
import com.dungeoneer.playerCharacter.domain.exception.ActionBlockedByStatusEffectException;
import com.dungeoneer.playerCharacter.domain.exception.SpellSlotExhaustedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GrimoireAndStatusEffectServiceTest {

    @Mock private SpringDataPlayerCharacterRepository characterRepository;
    @Mock private SpringDataSpellRepository spellRepository;
    @Mock private SpringDataCharacterSpellRepository characterSpellRepository;
    @Mock private SpringDataCharacterSpellSlotRepository spellSlotRepository;
    @Mock private SpringDataCharacterStatusEffectRepository characterStatusEffectRepository;
    @Mock private SpringDataStatusEffectRepository statusEffectRepository;

    private GrimoireService grimoireService;
    private StatusEffectService statusEffectService;

    private final UUID userId = UUID.randomUUID();
    private final UUID characterId = UUID.randomUUID();
    private final UUID spellId = UUID.randomUUID();
    private final UUID entryId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        grimoireService = new GrimoireService(
                characterRepository, spellRepository, characterSpellRepository,
                spellSlotRepository, characterStatusEffectRepository, statusEffectRepository
        );
        statusEffectService = new StatusEffectService(
                characterRepository, statusEffectRepository, characterStatusEffectRepository
        );
    }

    @Test
    void shouldConsumeSlotAndSetConcentrationOnCast() {
        PlayerCharacterJpaEntity character = new PlayerCharacterJpaEntity();
        when(characterRepository.findByIdAndUserId(characterId, userId)).thenReturn(Optional.of(character));
        when(characterStatusEffectRepository.findByCharacterIdOrderByAppliedAtAsc(characterId)).thenReturn(List.of());

        CharacterSpellJpaEntity entry = new CharacterSpellJpaEntity();
        entry.setId(entryId);
        entry.setCharacterId(characterId);
        entry.setSpellId(spellId);
        when(characterSpellRepository.findByIdAndCharacterId(entryId, characterId)).thenReturn(Optional.of(entry));

        SpellJpaEntity spell = new SpellJpaEntity();
        spell.setId(spellId);
        spell.setLevel(2);
        spell.setDuration("Concentration, up to 1 minute");
        when(spellRepository.findById(spellId)).thenReturn(Optional.of(spell));

        CharacterSpellSlotJpaEntity slot = new CharacterSpellSlotJpaEntity();
        slot.setSlotType("STANDARD");
        slot.setSpellLevel(2);
        slot.setSlotsMax(3);
        slot.setSlotsUsed(1);
        when(spellSlotRepository.findByCharacterIdAndSlotTypeAndSpellLevel(characterId, "STANDARD", 2))
                .thenReturn(Optional.of(slot));

        grimoireService.castSpell(characterId, userId, entryId,
                new ManageGrimoireUseCase.CastSpellCommand(2, "STANDARD", false, false, false));

        assertEquals(2, slot.getSlotsUsed());
        assertEquals(spellId, character.getConcentratingSpellId());
        verify(spellSlotRepository).save(slot);
        verify(characterRepository).save(character);
    }

    @Test
    void shouldClampSlotsUsedAndSetManualOverrideWhenLoweringSlotsMax() {
        PlayerCharacterJpaEntity character = new PlayerCharacterJpaEntity();
        when(characterRepository.findByIdAndUserId(characterId, userId)).thenReturn(Optional.of(character));

        CharacterSpellSlotJpaEntity slot = new CharacterSpellSlotJpaEntity();
        slot.setId(UUID.randomUUID());
        slot.setCharacterId(characterId);
        slot.setSlotType("STANDARD");
        slot.setSpellLevel(1);
        slot.setSlotsMax(4);
        slot.setSlotsUsed(4);
        slot.setManualOverride(false);

        when(spellSlotRepository.findByCharacterIdAndSlotTypeAndSpellLevel(characterId, "STANDARD", 1))
                .thenReturn(Optional.of(slot));
        when(spellSlotRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var updated = grimoireService.updateSpellSlot(characterId, userId,
                new ManageGrimoireUseCase.UpdateSpellSlotCommand("STANDARD", 1, null, 2, null));

        assertEquals(2, updated.slotsMax());
        assertEquals(2, updated.slotsUsed());
        assertEquals(0, updated.slotsRemaining());
        assertTrue(updated.isManualOverride());
    }

    @Test
    void shouldThrowWhenSpellSlotExhausted() {
        PlayerCharacterJpaEntity character = new PlayerCharacterJpaEntity();
        when(characterRepository.findByIdAndUserId(characterId, userId)).thenReturn(Optional.of(character));
        when(characterStatusEffectRepository.findByCharacterIdOrderByAppliedAtAsc(characterId)).thenReturn(List.of());

        CharacterSpellJpaEntity entry = new CharacterSpellJpaEntity();
        entry.setId(entryId);
        entry.setSpellId(spellId);
        when(characterSpellRepository.findByIdAndCharacterId(entryId, characterId)).thenReturn(Optional.of(entry));

        SpellJpaEntity spell = new SpellJpaEntity();
        spell.setId(spellId);
        spell.setLevel(1);
        when(spellRepository.findById(spellId)).thenReturn(Optional.of(spell));

        CharacterSpellSlotJpaEntity slot = new CharacterSpellSlotJpaEntity();
        slot.setSlotsMax(2);
        slot.setSlotsUsed(2);
        when(spellSlotRepository.findByCharacterIdAndSlotTypeAndSpellLevel(characterId, "STANDARD", 1))
                .thenReturn(Optional.of(slot));

        assertThrows(SpellSlotExhaustedException.class, () ->
                grimoireService.castSpell(characterId, userId, entryId,
                        new ManageGrimoireUseCase.CastSpellCommand(1, "STANDARD", false, false, false))
        );
    }

    @Test
    void shouldBlockCastWhenAfflictedByBlocksActionsStatusEffect() {
        PlayerCharacterJpaEntity character = new PlayerCharacterJpaEntity();
        when(characterRepository.findByIdAndUserId(characterId, userId)).thenReturn(Optional.of(character));

        UUID effectId = UUID.randomUUID();
        CharacterStatusEffectJpaEntity active = new CharacterStatusEffectJpaEntity();
        active.setStatusEffectId(effectId);
        when(characterStatusEffectRepository.findByCharacterIdOrderByAppliedAtAsc(characterId)).thenReturn(List.of(active));

        StatusEffectJpaEntity stunned = new StatusEffectJpaEntity();
        stunned.setId(effectId);
        stunned.setBlocksActions(true);
        when(statusEffectRepository.findAllById(List.of(effectId))).thenReturn(List.of(stunned));

        assertThrows(ActionBlockedByStatusEffectException.class, () ->
                grimoireService.castSpell(characterId, userId, entryId,
                        new ManageGrimoireUseCase.CastSpellCommand(1, "STANDARD", false, false, false))
        );
    }

    @Test
    void shouldBreakConcentrationAndExpireStatusEffectsOnTick() {
        PlayerCharacterJpaEntity character = new PlayerCharacterJpaEntity();
        character.setConcentratingSpellId(spellId);
        when(characterRepository.findByIdAndUserId(characterId, userId)).thenReturn(Optional.of(character));

        UUID effectId = UUID.randomUUID();
        StatusEffectJpaEntity incapacitated = new StatusEffectJpaEntity();
        incapacitated.setId(effectId);
        incapacitated.setSlug("incapacitated");
        incapacitated.setName("Incapacitado");
        incapacitated.setNameEn("Incapacitated");
        incapacitated.setBreaksConcentration(true);
        when(statusEffectRepository.findById(effectId)).thenReturn(Optional.of(incapacitated));

        CharacterStatusEffectJpaEntity saved = new CharacterStatusEffectJpaEntity();
        saved.setId(UUID.randomUUID());
        saved.setCharacterId(characterId);
        saved.setStatusEffectId(effectId);
        saved.setRemainingRounds(1);
        when(characterStatusEffectRepository.save(any())).thenReturn(saved);

        statusEffectService.applyStatusEffect(characterId, userId,
                new ManageStatusEffectsUseCase.ApplyStatusEffectCommand(effectId, null, "Trap", 1));

        assertNull(character.getConcentratingSpellId());
        verify(characterRepository).save(character);

        when(characterStatusEffectRepository.findByCharacterIdOrderByAppliedAtAsc(characterId)).thenReturn(List.of(saved));
        CombatStateDto afterTick = statusEffectService.tickRound(characterId, userId);

        verify(characterStatusEffectRepository).delete(saved);
        assertTrue(afterTick.canAct());
        assertTrue(afterTick.activeStatusEffects().isEmpty());
    }

    @Test
    void shouldAutoApplySelfStatusEffectsAndIgnoreTargetEffectsOnCast() {
        ReferenceDataRepository refRepo = mock(ReferenceDataRepository.class);
        GrimoireService serviceWithRef = new GrimoireService(
                characterRepository, spellRepository, characterSpellRepository,
                spellSlotRepository, characterStatusEffectRepository, statusEffectRepository,
                refRepo, null, null
        );

        PlayerCharacterJpaEntity character = new PlayerCharacterJpaEntity();
        character.setId(characterId);
        when(characterRepository.findByIdAndUserId(characterId, userId)).thenReturn(Optional.of(character));
        when(characterStatusEffectRepository.findByCharacterIdOrderByAppliedAtAsc(characterId)).thenReturn(List.of());

        CharacterSpellJpaEntity entry = new CharacterSpellJpaEntity();
        entry.setId(entryId);
        entry.setCharacterId(characterId);
        entry.setSpellId(spellId);
        when(characterSpellRepository.findByIdAndCharacterId(entryId, characterId)).thenReturn(Optional.of(entry));

        SpellJpaEntity spell = new SpellJpaEntity();
        spell.setId(spellId);
        spell.setName("Invisibilidade");
        spell.setLevel(2);
        spell.setDuration("1 hour");
        when(spellRepository.findById(spellId)).thenReturn(Optional.of(spell));

        CharacterSpellSlotJpaEntity slot = new CharacterSpellSlotJpaEntity();
        slot.setSlotType("STANDARD");
        slot.setSpellLevel(2);
        slot.setSlotsMax(2);
        slot.setSlotsUsed(0);
        when(spellSlotRepository.findByCharacterIdAndSlotTypeAndSpellLevel(characterId, "STANDARD", 2))
                .thenReturn(Optional.of(slot));

        UUID selfEffectId = UUID.randomUUID();
        UUID targetEffectId = UUID.randomUUID();
        when(refRepo.findSpellStatusEffectsBySpellIds(List.of(spellId))).thenReturn(Map.of(
                spellId, List.of(
                        new SpellStatusEffectDto(UUID.randomUUID(), selfEffectId, "invisible", "Invisível", "Invisible",
                                "Cannot be seen", "ON_CAST", null, 10, false, "SELF"),
                        new SpellStatusEffectDto(UUID.randomUUID(), targetEffectId, "blinded", "Cego", "Blinded",
                                "Cannot see", "ON_FAILED_SAVE", "CON", 1, true, "TARGET")
                )
        ));
        when(statusEffectRepository.findById(selfEffectId)).thenReturn(Optional.empty());

        serviceWithRef.castSpell(characterId, userId, entryId,
                new ManageGrimoireUseCase.CastSpellCommand(2, "STANDARD", false, false, false));

        verify(characterStatusEffectRepository, times(1)).save(argThat(saved ->
                selfEffectId.equals(saved.getStatusEffectId())
                        && spellId.equals(saved.getSourceSpellId())
                        && "Invisibilidade".equals(saved.getSourceName())
                        && Integer.valueOf(10).equals(saved.getRemainingRounds())
        ));
        verify(characterStatusEffectRepository, never()).save(argThat(saved ->
                targetEffectId.equals(saved.getStatusEffectId())
        ));
    }
}
