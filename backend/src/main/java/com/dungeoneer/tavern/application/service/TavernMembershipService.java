package com.dungeoneer.tavern.application.service;

import com.dungeoneer.tavern.application.dto.JoinTavernCommand;
import com.dungeoneer.tavern.application.dto.TavernMemberResult;
import com.dungeoneer.tavern.application.port.in.ManageTavernMembershipUseCase;
import com.dungeoneer.tavern.application.port.out.TavernMemberRepositoryPort;
import com.dungeoneer.tavern.application.port.out.TavernRepositoryPort;
import com.dungeoneer.tavern.domain.exception.InvalidInviteCodeException;
import com.dungeoneer.tavern.domain.exception.TavernAccessDeniedException;
import com.dungeoneer.tavern.domain.exception.TavernCapacityExceededException;
import com.dungeoneer.tavern.domain.exception.TavernConflictException;
import com.dungeoneer.tavern.domain.exception.TavernNotFoundException;
import com.dungeoneer.tavern.domain.model.MembershipStatus;
import com.dungeoneer.tavern.domain.model.Tavern;
import com.dungeoneer.tavern.domain.model.TavernMember;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class TavernMembershipService implements ManageTavernMembershipUseCase {

    private final TavernRepositoryPort tavernRepository;
    private final TavernMemberRepositoryPort memberRepository;

    public TavernMembershipService(
            TavernRepositoryPort tavernRepository,
            TavernMemberRepositoryPort memberRepository) {
        this.tavernRepository = tavernRepository;
        this.memberRepository = memberRepository;
    }

    @Override
    public TavernMemberResult requestJoin(UUID actorUserId, UUID tavernId, JoinTavernCommand command) {
        Tavern tavern = requireActiveTavern(tavernId);

        if (tavern.isPrivate()) {
            String candidate = command != null ? command.inviteCode() : null;
            if (!tavern.matchesInviteCode(candidate)) {
                throw new InvalidInviteCodeException("Invalid invite code for this Tavern");
            }
        }

        Instant now = Instant.now();
        Optional<TavernMember> existingOpt = memberRepository.findByTavernIdAndUserId(tavernId, actorUserId);
        TavernMember member;
        if (existingOpt.isPresent()) {
            member = existingOpt.get();
            if (member.getStatus() == MembershipStatus.REJECTED) {
                member.resubmitJoinRequest(now);
            } else {
                throw new TavernConflictException("User already has a membership or pending request for this Tavern");
            }
        } else {
            member = TavernMember.createJoinRequest(tavernId, actorUserId, now);
        }

        return toResult(memberRepository.save(member));
    }

    @Override
    public TavernMemberResult requestJoinByInviteCode(UUID actorUserId, String inviteCode) {
        if (inviteCode == null || inviteCode.isBlank()) {
            throw new InvalidInviteCodeException("Invite code is required");
        }
        String trimmedCode = inviteCode.trim();
        Tavern tavern = tavernRepository.findByInviteCode(trimmedCode)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new InvalidInviteCodeException("Invalid invite code"));
        return requestJoin(actorUserId, tavern.getId(), new JoinTavernCommand(trimmedCode));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TavernMemberResult> listMembers(UUID actorUserId, UUID tavernId) {
        requireActiveTavern(tavernId);
        memberRepository.findByTavernIdAndUserId(tavernId, actorUserId)
                .filter(TavernMember::isApproved)
                .orElseThrow(() -> new TavernAccessDeniedException("Only approved Tavern members can view member list"));

        return memberRepository.findByTavernId(tavernId).stream()
                .map(this::toResult)
                .toList();
    }

    @Override
    public TavernMemberResult approveMember(UUID actorUserId, UUID tavernId, UUID memberId) {
        tavernRepository.findByIdForUpdate(tavernId)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new TavernNotFoundException("Tavern not found: " + tavernId));

        requireManager(tavernId, actorUserId);
        TavernMember target = requireMemberInTavern(tavernId, memberId);

        if (target.getUserId().equals(actorUserId)) {
            throw new TavernAccessDeniedException("Users cannot approve their own membership request");
        }

        long currentCollaborators = memberRepository.countApprovedCollaborators(tavernId);
        if (currentCollaborators >= Tavern.MAX_COLLABORATORS) {
            throw new TavernCapacityExceededException("Tavern has reached the maximum of " + Tavern.MAX_COLLABORATORS + " collaborators");
        }

        target.approve(Instant.now());
        return toResult(memberRepository.save(target));
    }

    @Override
    public TavernMemberResult rejectMember(UUID actorUserId, UUID tavernId, UUID memberId) {
        requireActiveTavern(tavernId);
        requireManager(tavernId, actorUserId);
        TavernMember target = requireMemberInTavern(tavernId, memberId);

        if (target.getUserId().equals(actorUserId)) {
            throw new TavernAccessDeniedException("Users cannot reject their own membership request");
        }

        target.reject(Instant.now());
        return toResult(memberRepository.save(target));
    }

    @Override
    public TavernMemberResult promoteToWaiter(UUID actorUserId, UUID tavernId, UUID memberId) {
        requireActiveTavern(tavernId);
        requireBarkeeper(tavernId, actorUserId);
        TavernMember target = requireMemberInTavern(tavernId, memberId);

        if (target.getUserId().equals(actorUserId)) {
            throw new TavernAccessDeniedException("Users cannot promote themselves");
        }

        target.promoteToWaiter(Instant.now());
        return toResult(memberRepository.save(target));
    }

    @Override
    public TavernMemberResult demoteToDrunkard(UUID actorUserId, UUID tavernId, UUID memberId) {
        requireActiveTavern(tavernId);
        requireBarkeeper(tavernId, actorUserId);
        TavernMember target = requireMemberInTavern(tavernId, memberId);

        if (target.isBarkeeper()) {
            throw new TavernAccessDeniedException("Cannot demote the Barkeeper");
        }

        target.demoteToDrunkard(Instant.now());
        return toResult(memberRepository.save(target));
    }

    @Override
    public void removeMember(UUID actorUserId, UUID tavernId, UUID memberId) {
        requireActiveTavern(tavernId);
        requireManager(tavernId, actorUserId);
        TavernMember target = requireMemberInTavern(tavernId, memberId);

        if (target.isBarkeeper()) {
            throw new TavernAccessDeniedException("Cannot remove the Barkeeper from the Tavern");
        }

        memberRepository.delete(target);
    }

    @Override
    public void leaveTavern(UUID actorUserId, UUID tavernId) {
        requireActiveTavern(tavernId);
        TavernMember actor = memberRepository.findByTavernIdAndUserId(tavernId, actorUserId)
                .orElseThrow(() -> new TavernNotFoundException("Membership not found for user in Tavern: " + tavernId));

        if (actor.isBarkeeper()) {
            throw new TavernAccessDeniedException("Barkeeper cannot leave the Tavern; delete the Tavern instead");
        }

        memberRepository.delete(actor);
    }

    private Tavern requireActiveTavern(UUID tavernId) {
        return tavernRepository.findById(tavernId)
                .filter(t -> !t.isDeleted())
                .orElseThrow(() -> new TavernNotFoundException("Tavern not found: " + tavernId));
    }

    private TavernMember requireManager(UUID tavernId, UUID userId) {
        return memberRepository.findByTavernIdAndUserId(tavernId, userId)
                .filter(TavernMember::canManageTavern)
                .orElseThrow(() -> new TavernAccessDeniedException("Only Barkeeper or Waiter can manage members"));
    }

    private TavernMember requireBarkeeper(UUID tavernId, UUID userId) {
        return memberRepository.findByTavernIdAndUserId(tavernId, userId)
                .filter(m -> m.isApproved() && m.isBarkeeper())
                .orElseThrow(() -> new TavernAccessDeniedException("Only the Barkeeper can promote or demote Waiters"));
    }

    private TavernMember requireMemberInTavern(UUID tavernId, UUID memberId) {
        TavernMember member = memberRepository.findById(memberId)
                .orElseThrow(() -> new TavernNotFoundException("Tavern member not found: " + memberId));
        if (!member.getTavernId().equals(tavernId)) {
            throw new TavernNotFoundException("Tavern member not found in Tavern: " + tavernId);
        }
        return member;
    }

    private TavernMemberResult toResult(TavernMember member) {
        return new TavernMemberResult(
                member.getId(),
                member.getTavernId(),
                member.getUserId(),
                member.getRole(),
                member.getStatus(),
                member.getJoinedAt(),
                member.getUpdatedAt()
        );
    }
}
