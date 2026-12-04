package com.dungeoneer.tavern.application.service;

import com.dungeoneer.tavern.application.dto.CreateTavernCommand;
import com.dungeoneer.tavern.application.dto.TavernResult;
import com.dungeoneer.tavern.application.dto.UpdateTavernCommand;
import com.dungeoneer.tavern.application.port.in.ManageTavernUseCase;
import com.dungeoneer.tavern.application.port.out.TavernMemberRepositoryPort;
import com.dungeoneer.tavern.application.port.out.TavernRepositoryPort;
import com.dungeoneer.tavern.domain.exception.InvalidInviteCodeException;
import com.dungeoneer.tavern.domain.exception.TavernAccessDeniedException;
import com.dungeoneer.tavern.domain.exception.TavernNotFoundException;
import com.dungeoneer.tavern.domain.model.Tavern;
import com.dungeoneer.tavern.domain.model.TavernMember;
import com.dungeoneer.tavern.domain.model.TavernVisibility;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class TavernService implements ManageTavernUseCase {

    private static final String REQUIRED_CREATOR_ROLE = "DUNGEON_MASTER";

    private final TavernRepositoryPort tavernRepository;
    private final TavernMemberRepositoryPort memberRepository;
    private final InviteCodeGenerator inviteCodeGenerator;

    public TavernService(
            TavernRepositoryPort tavernRepository,
            TavernMemberRepositoryPort memberRepository,
            InviteCodeGenerator inviteCodeGenerator) {
        this.tavernRepository = tavernRepository;
        this.memberRepository = memberRepository;
        this.inviteCodeGenerator = inviteCodeGenerator;
    }

    @Override
    public TavernResult createTavern(UUID actorUserId, Set<String> actorRoles, CreateTavernCommand command) {
        if (actorRoles == null || !actorRoles.contains(REQUIRED_CREATOR_ROLE)) {
            throw new TavernAccessDeniedException("Only users with DUNGEON_MASTER role can create a Tavern");
        }

        Instant now = Instant.now();
        String inviteCode = command.visibility() == TavernVisibility.PRIVATE ? inviteCodeGenerator.generate() : null;
        Tavern tavern = Tavern.create(
                command.name(),
                command.description(),
                actorUserId,
                command.visibility(),
                inviteCode,
                now
        );
        Tavern savedTavern = tavernRepository.save(tavern);

        TavernMember barkeeper = TavernMember.createBarkeeper(savedTavern.getId(), actorUserId, now);
        TavernMember savedMember = memberRepository.save(barkeeper);

        return toResult(savedTavern, savedMember, 0L);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TavernResult> listPublicTaverns(UUID actorUserId) {
        return enrichTaverns(tavernRepository.findAllPublic(), actorUserId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TavernResult> listMyTaverns(UUID actorUserId) {
        return enrichTaverns(tavernRepository.findByMemberUserId(actorUserId), actorUserId);
    }

    private List<TavernResult> enrichTaverns(List<Tavern> taverns, UUID actorUserId) {
        if (taverns == null || taverns.isEmpty()) {
            return List.of();
        }
        List<UUID> tavernIds = taverns.stream().map(Tavern::getId).toList();
        java.util.Map<UUID, TavernMember> memberships = actorUserId != null
                ? memberRepository.findByTavernIdsAndUserId(tavernIds, actorUserId)
                : java.util.Map.of();
        java.util.Map<UUID, Long> collaboratorCounts = memberRepository.countApprovedCollaboratorsByTavernIds(tavernIds);
        return taverns.stream()
                .map(tavern -> toResult(
                        tavern,
                        memberships.get(tavern.getId()),
                        collaboratorCounts.getOrDefault(tavern.getId(), 0L)
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TavernResult getTavernDetails(UUID actorUserId, UUID tavernId, String inviteCode) {
        Tavern tavern = requireActiveTavern(tavernId);
        Optional<TavernMember> membershipOpt = memberRepository.findByTavernIdAndUserId(tavernId, actorUserId);

        if (tavern.isPrivate()) {
            boolean isApprovedMember = membershipOpt.map(TavernMember::isApproved).orElse(false);
            if (!isApprovedMember) {
                if (inviteCode != null && !inviteCode.isBlank()) {
                    if (!tavern.matchesInviteCode(inviteCode)) {
                        throw new InvalidInviteCodeException("Invalid invite code for this Tavern");
                    }
                } else {
                    throw new TavernAccessDeniedException("Access denied to private Tavern");
                }
            }
        }

        long collaboratorCount = memberRepository.countApprovedCollaborators(tavernId);
        return toResult(tavern, membershipOpt.orElse(null), collaboratorCount);
    }

    @Override
    public TavernResult updateTavern(UUID actorUserId, UUID tavernId, UpdateTavernCommand command) {
        Tavern tavern = requireActiveTavern(tavernId);
        TavernMember actor = requireManager(tavernId, actorUserId);

        if (command.visibility() != tavern.getVisibility() && !actor.canUpdateVisibility()) {
            throw new TavernAccessDeniedException("Only the Barkeeper can update Tavern visibility");
        }

        String fallbackCode = command.visibility() == TavernVisibility.PRIVATE ? inviteCodeGenerator.generate() : null;
        tavern.updateMetadata(command.name(), command.description(), command.visibility(), fallbackCode, Instant.now());

        Tavern saved = tavernRepository.save(tavern);
        long collaboratorCount = memberRepository.countApprovedCollaborators(tavernId);
        return toResult(saved, actor, collaboratorCount);
    }

    @Override
    public TavernResult updateVisibility(UUID actorUserId, UUID tavernId, TavernVisibility visibility) {
        Tavern tavern = requireActiveTavern(tavernId);
        TavernMember actor = memberRepository.findByTavernIdAndUserId(tavernId, actorUserId)
                .filter(TavernMember::canUpdateVisibility)
                .orElseThrow(() -> new TavernAccessDeniedException("Only the Barkeeper can update Tavern visibility"));

        String fallbackCode = visibility == TavernVisibility.PRIVATE ? inviteCodeGenerator.generate() : null;
        tavern.updateVisibility(visibility, fallbackCode, Instant.now());

        Tavern saved = tavernRepository.save(tavern);
        long collaboratorCount = memberRepository.countApprovedCollaborators(tavernId);
        return toResult(saved, actor, collaboratorCount);
    }

    @Override
    public TavernResult regenerateInviteCode(UUID actorUserId, UUID tavernId) {
        Tavern tavern = requireActiveTavern(tavernId);
        TavernMember actor = requireManager(tavernId, actorUserId);

        tavern.regenerateInviteCode(inviteCodeGenerator.generate(), Instant.now());
        Tavern saved = tavernRepository.save(tavern);
        long collaboratorCount = memberRepository.countApprovedCollaborators(tavernId);
        return toResult(saved, actor, collaboratorCount);
    }

    @Override
    public void deleteTavern(UUID actorUserId, UUID tavernId) {
        Tavern tavern = requireActiveTavern(tavernId);
        TavernMember actor = memberRepository.findByTavernIdAndUserId(tavernId, actorUserId)
                .filter(TavernMember::canDeleteTavern)
                .orElseThrow(() -> new TavernAccessDeniedException("Only the Barkeeper can delete a Tavern"));

        tavern.softDelete(Instant.now());
        tavernRepository.save(tavern);
    }

    private Tavern requireActiveTavern(UUID tavernId) {
        return tavernRepository.findById(tavernId)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new TavernNotFoundException("Tavern not found: " + tavernId));
    }

    private TavernMember requireManager(UUID tavernId, UUID userId) {
        return memberRepository.findByTavernIdAndUserId(tavernId, userId)
                .filter(TavernMember::canManageTavern)
                .orElseThrow(() -> new TavernAccessDeniedException("Only Barkeeper or Waiter can manage this Tavern"));
    }

    private TavernResult toResult(Tavern tavern, TavernMember membership, long collaboratorCount) {
        boolean canSeeInviteCode = membership != null && membership.canManageTavern();
        return new TavernResult(
                tavern.getId(),
                tavern.getName(),
                tavern.getDescription(),
                tavern.getOwnerId(),
                tavern.getVisibility(),
                canSeeInviteCode ? tavern.getInviteCode() : null,
                tavern.getCreatedAt(),
                tavern.getUpdatedAt(),
                membership != null ? membership.getRole() : null,
                membership != null ? membership.getStatus() : null,
                collaboratorCount
        );
    }
}
