package com.dungeoneer.tavern.adapter.in.web;

import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewArchetypeRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewFeatRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewItemRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewLineageRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewSpellRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewStatusEffectRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewSubclassRequest;
import com.dungeoneer.tavern.application.dto.TavernHomebrewEntryResponse;
import com.dungeoneer.tavern.application.dto.TavernPendingQueueResponse;
import com.dungeoneer.tavern.application.port.in.TavernHomebrewUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/taverns")
@Validated
@Tag(name = "Tavern Homebrew", description = "Tavern-scoped homebrew CRUD, moderation, and modular catalogs")
public class TavernHomebrewController {

    private final TavernHomebrewUseCase homebrewUseCase;

    public TavernHomebrewController(TavernHomebrewUseCase homebrewUseCase) {
        this.homebrewUseCase = homebrewUseCase;
    }

    @PostMapping("/{tavernId}/homebrew/spells")
    @Operation(summary = "Create a homebrew spell in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> createSpell(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewSpellRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(homebrewUseCase.createSpell(userId, tavernId, moduleTag, request));
    }

    @PutMapping("/{tavernId}/homebrew/spells/{id}")
    @Operation(summary = "Update a homebrew spell in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> updateSpell(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID id,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewSpellRequest request) {
        return ResponseEntity.ok(homebrewUseCase.updateSpell(userId, tavernId, id, moduleTag, request));
    }

    @PostMapping("/{tavernId}/homebrew/feats")
    @Operation(summary = "Create a homebrew feat in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> createFeat(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewFeatRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(homebrewUseCase.createFeat(userId, tavernId, moduleTag, request));
    }

    @PutMapping("/{tavernId}/homebrew/feats/{id}")
    @Operation(summary = "Update a homebrew feat in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> updateFeat(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID id,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewFeatRequest request) {
        return ResponseEntity.ok(homebrewUseCase.updateFeat(userId, tavernId, id, moduleTag, request));
    }

    @PostMapping("/{tavernId}/homebrew/items")
    @Operation(summary = "Create a homebrew item in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> createItem(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(homebrewUseCase.createItem(userId, tavernId, moduleTag, request));
    }

    @PutMapping("/{tavernId}/homebrew/items/{id}")
    @Operation(summary = "Update a homebrew item in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> updateItem(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID id,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewItemRequest request) {
        return ResponseEntity.ok(homebrewUseCase.updateItem(userId, tavernId, id, moduleTag, request));
    }

    @PostMapping("/{tavernId}/homebrew/archetypes")
    @Operation(summary = "Create a homebrew archetype in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> createArchetype(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewArchetypeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(homebrewUseCase.createArchetype(userId, tavernId, moduleTag, request));
    }

    @PutMapping("/{tavernId}/homebrew/archetypes/{id}")
    @Operation(summary = "Update a homebrew archetype in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> updateArchetype(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID id,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewArchetypeRequest request) {
        return ResponseEntity.ok(homebrewUseCase.updateArchetype(userId, tavernId, id, moduleTag, request));
    }

    @PostMapping("/{tavernId}/homebrew/subclasses")
    @Operation(summary = "Create a homebrew subclass in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> createSubclass(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewSubclassRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(homebrewUseCase.createSubclass(userId, tavernId, moduleTag, request));
    }

    @PutMapping("/{tavernId}/homebrew/subclasses/{id}")
    @Operation(summary = "Update a homebrew subclass in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> updateSubclass(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID id,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewSubclassRequest request) {
        return ResponseEntity.ok(homebrewUseCase.updateSubclass(userId, tavernId, id, moduleTag, request));
    }

    @PostMapping("/{tavernId}/homebrew/lineages")
    @Operation(summary = "Create a homebrew lineage in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> createLineage(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewLineageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(homebrewUseCase.createLineage(userId, tavernId, moduleTag, request));
    }

    @PutMapping("/{tavernId}/homebrew/lineages/{id}")
    @Operation(summary = "Update a homebrew lineage in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> updateLineage(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID id,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewLineageRequest request) {
        return ResponseEntity.ok(homebrewUseCase.updateLineage(userId, tavernId, id, moduleTag, request));
    }

    @PostMapping("/{tavernId}/homebrew/status-effects")
    @Operation(summary = "Create a homebrew status effect in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> createStatusEffect(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewStatusEffectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(homebrewUseCase.createStatusEffect(userId, tavernId, moduleTag, request));
    }

    @PutMapping("/{tavernId}/homebrew/status-effects/{id}")
    @Operation(summary = "Update a homebrew status effect in a Tavern")
    public ResponseEntity<TavernHomebrewEntryResponse> updateStatusEffect(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable UUID id,
            @RequestParam(required = false) @Size(max = 80) String moduleTag,
            @Valid @RequestBody CreateHomebrewStatusEffectRequest request) {
        return ResponseEntity.ok(homebrewUseCase.updateStatusEffect(userId, tavernId, id, moduleTag, request));
    }

    @DeleteMapping("/{tavernId}/homebrew/{category}/{id}")
    @Operation(summary = "Soft-delete a homebrew entry in a Tavern")
    public ResponseEntity<Void> deleteEntry(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable String category,
            @PathVariable UUID id) {
        homebrewUseCase.deleteEntry(userId, tavernId, category, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{tavernId}/homebrew/{category}/{id}/approve")
    @Operation(summary = "Approve a PENDING homebrew entry (BARKEEPER or WAITER)")
    public ResponseEntity<TavernHomebrewEntryResponse> approveEntry(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable String category,
            @PathVariable UUID id) {
        return ResponseEntity.ok(homebrewUseCase.approveEntry(userId, tavernId, category, id));
    }

    @PostMapping("/{tavernId}/homebrew/{category}/{id}/reject")
    @Operation(summary = "Reject a PENDING homebrew entry (BARKEEPER or WAITER)")
    public ResponseEntity<TavernHomebrewEntryResponse> rejectEntry(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable String category,
            @PathVariable UUID id) {
        return ResponseEntity.ok(homebrewUseCase.rejectEntry(userId, tavernId, category, id));
    }

    @GetMapping("/{tavernId}/homebrew/pending")
    @Operation(summary = "List PENDING homebrew moderation queue for a Tavern (BARKEEPER or WAITER)")
    public ResponseEntity<TavernPendingQueueResponse> listPendingQueue(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId) {
        return ResponseEntity.ok(homebrewUseCase.listPendingQueue(userId, tavernId));
    }

    @GetMapping("/{tavernId}/homebrew")
    @Operation(summary = "List PUBLISHED homebrew entries for a Tavern")
    public ResponseEntity<List<TavernHomebrewEntryResponse>> listTavernCatalog(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String moduleTag,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit) {
        return ResponseEntity.ok(homebrewUseCase.listTavernCatalog(userId, tavernId, category, moduleTag, q, limit));
    }

    @GetMapping("/{tavernId}/homebrew/{category}")
    @Operation(summary = "List PUBLISHED homebrew entries of a specific category for a Tavern")
    public ResponseEntity<List<TavernHomebrewEntryResponse>> listTavernCategoryCatalog(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID tavernId,
            @PathVariable String category,
            @RequestParam(required = false) String moduleTag,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit) {
        return ResponseEntity.ok(homebrewUseCase.listTavernCatalog(userId, tavernId, category, moduleTag, q, limit));
    }

    @GetMapping("/homebrew/catalog")
    @Operation(summary = "Query PUBLISHED homebrew entries across multiple accessible Taverns")
    public ResponseEntity<List<TavernHomebrewEntryResponse>> listModularCatalog(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam(required = false) List<UUID> tavernIds,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String moduleTag,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit) {
        return ResponseEntity.ok(homebrewUseCase.listModularCatalog(userId, tavernIds, category, moduleTag, q, limit));
    }
}
