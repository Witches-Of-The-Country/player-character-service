package com.dungeoneer.playerCharacter.adapter.in.web.controller;

import com.dungeoneer.playerCharacter.adapter.out.persistence.SpringDataStatusEffectRepository;
import com.dungeoneer.playerCharacter.adapter.out.persistence.StatusEffectJpaEntity;
import com.dungeoneer.playerCharacter.application.dto.StatusEffectDto;
import com.dungeoneer.playerCharacter.domain.exception.RestValidationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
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
        if ("HOMEBREW".equalsIgnoreCase(ruleset != null ? ruleset.trim() : "")) {
            throw new RestValidationException("Official reference encyclopedia does not serve HOMEBREW status effects. Use /api/taverns/{tavernId}/homebrew/status-effects.");
        }
        String trimmedQuery = (q == null || q.isBlank()) ? null : q.trim();
        PageRequest page = PageRequest.of(0, Math.min(100, Math.max(1, limit)));
        List<StatusEffectJpaEntity> entities = repository.searchStatusEffects(ruleset, null, trimmedQuery, page);
        List<StatusEffectDto> results = entities.stream().map(this::toDto).toList();
        return ResponseEntity.ok(results);
    }

    private StatusEffectDto toDto(StatusEffectJpaEntity e) {
        return new StatusEffectDto(
                e.getId(), e.getRuleset(), e.getSlug(), e.getNameEn(), e.getName(), e.getDescription(),
                e.isSkipsTurn(), e.isBlocksActions(), e.isBlocksReactions(), e.isBlocksMovement(),
                e.isBreaksConcentration(), e.getModifiers(), e.getSource(), e.getOwnerId()
        );
    }
}
