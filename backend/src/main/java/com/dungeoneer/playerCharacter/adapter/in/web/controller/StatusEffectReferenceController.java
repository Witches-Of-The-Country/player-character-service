package com.dungeoneer.playerCharacter.adapter.in.web.controller;

import com.dungeoneer.playerCharacter.adapter.out.persistence.SpringDataStatusEffectRepository;
import com.dungeoneer.playerCharacter.adapter.out.persistence.StatusEffectJpaEntity;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewStatusEffectRequest;
import com.dungeoneer.playerCharacter.application.dto.StatusEffectDto;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/reference/status-effects")
public class StatusEffectReferenceController {

    private final SpringDataStatusEffectRepository repository;

    public StatusEffectReferenceController(SpringDataStatusEffectRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<List<StatusEffectDto>> list(
            @RequestParam(defaultValue = "SRD_2014") String ruleset,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "false") boolean includeHomebrew,
            @RequestHeader(value = "X-User-Id", required = false) UUID userId
    ) {
        String trimmedQuery = (q == null || q.isBlank()) ? null : q.trim();
        PageRequest page = PageRequest.of(0, Math.min(100, Math.max(1, limit)));
        List<StatusEffectJpaEntity> entities = includeHomebrew
                ? repository.searchStatusEffectsIncludingHomebrew(ruleset, userId, trimmedQuery, page)
                : repository.searchStatusEffects(ruleset, userId, trimmedQuery, page);
        List<StatusEffectDto> results = entities.stream().map(this::toDto).toList();
        return ResponseEntity.ok(results);
    }

    @PostMapping
    public ResponseEntity<StatusEffectDto> create(
            @RequestHeader("X-User-Id") UUID userId,
            @Valid @RequestBody CreateHomebrewStatusEffectRequest request
    ) {
        StatusEffectJpaEntity entity = new StatusEffectJpaEntity();
        entity.setRuleset(request.ruleset());
        entity.setSlug(toSlug(request.nameEn() != null && !request.nameEn().isBlank() ? request.nameEn() : request.name())
                + "-" + UUID.randomUUID().toString().substring(0, 6));
        entity.setName(request.name().trim());
        entity.setNameEn(request.nameEn() != null && !request.nameEn().isBlank() ? request.nameEn().trim() : request.name().trim());
        entity.setDescription(request.description().trim());
        entity.setSkipsTurn(request.skipsTurn());
        entity.setBlocksActions(request.blocksActions());
        entity.setBlocksReactions(request.blocksReactions());
        entity.setBlocksMovement(request.blocksMovement());
        entity.setBreaksConcentration(request.breaksConcentration());
        entity.setModifiers(request.modifiers() != null ? request.modifiers() : Map.of());
        entity.setSource("HOMEBREW");
        entity.setOwnerId(userId);

        return ResponseEntity.status(HttpStatus.CREATED).body(toDto(repository.save(entity)));
    }

    private StatusEffectDto toDto(StatusEffectJpaEntity e) {
        return new StatusEffectDto(
                e.getId(), e.getRuleset(), e.getSlug(), e.getNameEn(), e.getName(), e.getDescription(),
                e.isSkipsTurn(), e.isBlocksActions(), e.isBlocksReactions(), e.isBlocksMovement(),
                e.isBreaksConcentration(), e.getModifiers(), e.getSource(), e.getOwnerId()
        );
    }

    private String toSlug(String input) {
        return input.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }
}
