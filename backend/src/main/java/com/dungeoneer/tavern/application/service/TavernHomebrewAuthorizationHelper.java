package com.dungeoneer.tavern.application.service;

import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;
import com.dungeoneer.tavern.application.port.out.TavernMemberRepositoryPort;
import com.dungeoneer.tavern.application.port.out.TavernRepositoryPort;
import com.dungeoneer.tavern.domain.exception.TavernAccessDeniedException;
import com.dungeoneer.tavern.domain.exception.TavernNotFoundException;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import com.dungeoneer.tavern.domain.model.Tavern;
import com.dungeoneer.tavern.domain.model.TavernMember;
import com.dungeoneer.tavern.domain.model.TavernVisibility;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Component
public class TavernHomebrewAuthorizationHelper {

    private final TavernRepositoryPort tavernRepository;
    private final TavernMemberRepositoryPort memberRepository;

    public TavernHomebrewAuthorizationHelper(
            TavernRepositoryPort tavernRepository,
            TavernMemberRepositoryPort memberRepository) {
        this.tavernRepository = tavernRepository;
        this.memberRepository = memberRepository;
    }

    public Tavern requireActiveTavern(UUID tavernId) {
        return tavernRepository.findById(tavernId)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new TavernNotFoundException("Tavern not found: " + tavernId));
    }

    public TavernMember requireApprovedMember(UUID tavernId, UUID userId) {
        requireActiveTavern(tavernId);
        return memberRepository.findByTavernIdAndUserId(tavernId, userId)
                .filter(TavernMember::isApproved)
                .orElseThrow(() -> new TavernAccessDeniedException("Only approved Tavern members can perform this action"));
    }

    public TavernMember requireManager(UUID tavernId, UUID userId) {
        requireActiveTavern(tavernId);
        return memberRepository.findByTavernIdAndUserId(tavernId, userId)
                .filter(TavernMember::canManageTavern)
                .orElseThrow(() -> new TavernAccessDeniedException("Only Barkeeper or Waiter can moderate or manage Tavern homebrew"));
    }

    public void requireReadAccess(UUID tavernId, UUID userId) {
        Tavern tavern = requireActiveTavern(tavernId);
        if (tavern.isPublic()) {
            return;
        }
        boolean isMember = memberRepository.findByTavernIdAndUserId(tavernId, userId)
                .map(TavernMember::isApproved)
                .orElse(false);
        if (!isMember) {
            throw new TavernAccessDeniedException("Access denied to private Tavern homebrew catalog");
        }
    }

    public List<UUID> resolveAccessibleCatalogTaverns(UUID userId, List<UUID> requestedTavernIds) {
        if (requestedTavernIds == null || requestedTavernIds.isEmpty()) {
            Set<UUID> accessible = new LinkedHashSet<>();
            tavernRepository.findAllPublic().forEach(t -> accessible.add(t.getId()));
            tavernRepository.findByMemberUserId(userId).forEach(t -> accessible.add(t.getId()));
            return new ArrayList<>(accessible);
        }
        List<UUID> distinctRequested = requestedTavernIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (distinctRequested.isEmpty()) {
            return List.of();
        }
        Map<UUID, TavernMember> memberships = memberRepository.findByTavernIdsAndUserId(distinctRequested, userId);
        List<UUID> result = new ArrayList<>(distinctRequested.size());
        for (UUID tavernId : distinctRequested) {
            Tavern tavern = tavernRepository.findById(tavernId)
                    .filter(t -> !t.isDeleted())
                    .orElseThrow(() -> new TavernNotFoundException("Tavern not found: " + tavernId));
            if (tavern.getVisibility() != TavernVisibility.PUBLIC) {
                TavernMember member = memberships.get(tavernId);
                if (member == null || !member.isApproved()) {
                    throw new TavernAccessDeniedException("Access denied to private Tavern homebrew catalog");
                }
            }
            result.add(tavernId);
        }
        return result;
    }

    public void verifyBelongsToTavern(UUID entryTavernId, UUID pathTavernId) {
        if (entryTavernId == null || !Objects.equals(entryTavernId, pathTavernId)) {
            throw new TavernNotFoundException("Homebrew entry not found in Tavern: " + pathTavernId);
        }
    }

    public void verifyWritePermission(TavernMember actor, UUID entryAuthorId) {
        if (actor.canManageTavern()) {
            return;
        }
        if (actor.isDrunkard() && Objects.equals(actor.getUserId(), entryAuthorId)) {
            return;
        }
        throw new TavernAccessDeniedException("Drunkards can only edit or delete their own homebrew entries");
    }

    public ModerationStatus resolveStatusOnCreate(TavernMember actor) {
        return actor.canManageTavern() ? ModerationStatus.PUBLISHED : ModerationStatus.PENDING;
    }

    public ModerationStatus resolveStatusOnUpdate(TavernMember actor) {
        return actor.canManageTavern() ? ModerationStatus.PUBLISHED : ModerationStatus.PENDING;
    }

    public void validateAttachableHomebrew(UUID tavernId, UUID actorUserId, boolean isHomebrew, ModerationStatus status, Instant deletedAt) {
        if (!isHomebrew) {
            return;
        }
        if (deletedAt != null) {
            throw new CharacterValidationException("Cannot attach a soft-deleted homebrew entry to a character");
        }
        if (status != ModerationStatus.PUBLISHED) {
            throw new CharacterValidationException("Cannot attach an unpublished homebrew entry (status: " + status + ")");
        }
        if (tavernId != null && actorUserId != null) {
            requireReadAccess(tavernId, actorUserId);
        }
    }
}
