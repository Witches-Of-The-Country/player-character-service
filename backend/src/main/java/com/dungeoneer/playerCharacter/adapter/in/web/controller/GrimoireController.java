package com.dungeoneer.playerCharacter.adapter.in.web.controller;

import com.dungeoneer.playerCharacter.application.dto.CharacterSpellDto;
import com.dungeoneer.playerCharacter.application.dto.CharacterSpellSlotDto;
import com.dungeoneer.playerCharacter.application.dto.CharacterStatusEffectDto;
import com.dungeoneer.playerCharacter.application.dto.CombatStateDto;
import com.dungeoneer.playerCharacter.application.port.in.ManageGrimoireUseCase;
import com.dungeoneer.playerCharacter.application.port.in.ManageStatusEffectsUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/characters/{characterId}")
public class GrimoireController {

    private final ManageGrimoireUseCase grimoireUseCase;
    private final ManageStatusEffectsUseCase statusEffectsUseCase;

    public GrimoireController(
            ManageGrimoireUseCase grimoireUseCase,
            ManageStatusEffectsUseCase statusEffectsUseCase
    ) {
        this.grimoireUseCase = grimoireUseCase;
        this.statusEffectsUseCase = statusEffectsUseCase;
    }

    public record AddSpellRequest(
            @NotNull UUID spellId,
            String sourceType,
            UUID sourceId,
            String castingMode,
            String spellcastingAbility,
            boolean isPrepared,
            @Min(0) @Max(99) Integer freeCastsMax,
            String resetOn,
            String notes
    ) {}

    public record PrepareSpellRequest(boolean isPrepared) {}

    public record CastSpellRequest(
            @Min(1) @Max(9) Integer slotLevel,
            String slotType,
            boolean useFreeCast,
            boolean isRitual,
            boolean overrideStatusBlock
    ) {}

    public record UpdateSpellSlotRequest(
            @Pattern(regexp = "^(?i)(STANDARD|PACT)$", message = "slotType must be STANDARD or PACT")
            String slotType,
            @Min(1) @Max(9) int spellLevel,
            @Min(0) @Max(20) Integer slotsUsed,
            @Min(0) @Max(20) Integer slotsMax,
            Boolean isManualOverride
    ) {}

    public record ApplyStatusEffectRequest(
            @NotNull UUID statusEffectId,
            UUID sourceSpellId,
            String sourceName,
            @Min(0) @Max(9999) Integer remainingRounds
    ) {}

    @GetMapping("/spells")
    public ResponseEntity<List<CharacterSpellDto>> getSpells(
            @PathVariable UUID characterId,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        return ResponseEntity.ok(grimoireUseCase.getCharacterSpells(characterId, userId));
    }

    @PostMapping("/spells")
    public ResponseEntity<CharacterSpellDto> addSpell(
            @PathVariable UUID characterId,
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody AddSpellRequest request
    ) {
        CharacterSpellDto created = grimoireUseCase.addSpell(
                characterId,
                userId,
                new ManageGrimoireUseCase.AddSpellCommand(
                        request.spellId(),
                        request.sourceType(),
                        request.sourceId(),
                        request.castingMode(),
                        request.spellcastingAbility(),
                        request.isPrepared(),
                        request.freeCastsMax(),
                        request.resetOn(),
                        request.notes()
                )
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/spells/{entryId}")
    public ResponseEntity<CharacterSpellDto> setPrepared(
            @PathVariable UUID characterId,
            @PathVariable UUID entryId,
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody PrepareSpellRequest request
    ) {
        return ResponseEntity.ok(grimoireUseCase.setSpellPrepared(characterId, userId, entryId, request.isPrepared()));
    }

    @DeleteMapping("/spells/{entryId}")
    public ResponseEntity<Void> removeSpell(
            @PathVariable UUID characterId,
            @PathVariable UUID entryId,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        grimoireUseCase.removeSpell(characterId, userId, entryId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/spells/{entryId}/cast")
    public ResponseEntity<Void> castSpell(
            @PathVariable UUID characterId,
            @PathVariable UUID entryId,
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody(required = false) CastSpellRequest request
    ) {
        CastSpellRequest req = request != null ? request : new CastSpellRequest(null, "STANDARD", false, false, false);
        grimoireUseCase.castSpell(
                characterId,
                userId,
                entryId,
                new ManageGrimoireUseCase.CastSpellCommand(
                        req.slotLevel(),
                        req.slotType(),
                        req.useFreeCast(),
                        req.isRitual(),
                        req.overrideStatusBlock()
                )
        );
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/spell-slots")
    public ResponseEntity<List<CharacterSpellSlotDto>> getSpellSlots(
            @PathVariable UUID characterId,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        return ResponseEntity.ok(grimoireUseCase.getSpellSlots(characterId, userId));
    }

    @PatchMapping("/spell-slots")
    public ResponseEntity<CharacterSpellSlotDto> updateSpellSlot(
            @PathVariable UUID characterId,
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody UpdateSpellSlotRequest request
    ) {
        return ResponseEntity.ok(grimoireUseCase.updateSpellSlot(
                characterId,
                userId,
                new ManageGrimoireUseCase.UpdateSpellSlotCommand(
                        request.slotType(),
                        request.spellLevel(),
                        request.slotsUsed(),
                        request.slotsMax(),
                        request.isManualOverride()
                )
        ));
    }

    @PostMapping("/spell-slots/reset")
    public ResponseEntity<List<CharacterSpellSlotDto>> resetSpellSlots(
            @PathVariable UUID characterId,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        return ResponseEntity.ok(grimoireUseCase.resetSpellSlots(characterId, userId));
    }

    @DeleteMapping("/concentration")
    public ResponseEntity<Void> breakConcentration(
            @PathVariable UUID characterId,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        grimoireUseCase.breakConcentration(characterId, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/status-effects")
    public ResponseEntity<CharacterStatusEffectDto> applyStatusEffect(
            @PathVariable UUID characterId,
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody ApplyStatusEffectRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(statusEffectsUseCase.applyStatusEffect(
                characterId,
                userId,
                new ManageStatusEffectsUseCase.ApplyStatusEffectCommand(
                        request.statusEffectId(),
                        request.sourceSpellId(),
                        request.sourceName(),
                        request.remainingRounds()
                )
        ));
    }

    @DeleteMapping("/status-effects/{entryId}")
    public ResponseEntity<Void> removeStatusEffect(
            @PathVariable UUID characterId,
            @PathVariable UUID entryId,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        statusEffectsUseCase.removeStatusEffect(characterId, userId, entryId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/status-effects/tick")
    public ResponseEntity<CombatStateDto> tickRound(
            @PathVariable UUID characterId,
            @RequestHeader("X-User-Id") UUID userId
    ) {
        return ResponseEntity.ok(statusEffectsUseCase.tickRound(characterId, userId));
    }
}
