package com.dungeoneer.tavern.application.service;

import com.dungeoneer.tavern.application.dto.JoinTavernCommand;
import com.dungeoneer.tavern.application.dto.TavernMemberResult;
import com.dungeoneer.tavern.application.port.out.TavernMemberRepositoryPort;
import com.dungeoneer.tavern.application.port.out.TavernRepositoryPort;
import com.dungeoneer.tavern.domain.exception.InvalidInviteCodeException;
import com.dungeoneer.tavern.domain.exception.TavernAccessDeniedException;
import com.dungeoneer.tavern.domain.exception.TavernCapacityExceededException;
import com.dungeoneer.tavern.domain.model.MembershipStatus;
import com.dungeoneer.tavern.domain.model.Tavern;
import com.dungeoneer.tavern.domain.model.TavernMember;
import com.dungeoneer.tavern.domain.model.TavernRole;
import com.dungeoneer.tavern.domain.model.TavernVisibility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TavernMembershipServiceTest {

    @Mock
    private TavernRepositoryPort tavernRepository;

    @Mock
    private TavernMemberRepositoryPort memberRepository;

    private TavernMembershipService membershipService;

    @BeforeEach
    void setUp() {
        membershipService = new TavernMembershipService(tavernRepository, memberRepository);
    }

    @Test
    @DisplayName("TP-02: Joining PUBLIC Tavern creates PENDING DRUNKARD request requiring approval")
    void joinPublicTavernCreatesPendingAndApproves() {
        UUID ownerId = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern pub = Tavern.create("Public Inn", null, ownerId, TavernVisibility.PUBLIC, null, now);
        TavernMember barkeeper = TavernMember.createBarkeeper(pub.getId(), ownerId, now);

        when(tavernRepository.findById(pub.getId())).thenReturn(Optional.of(pub));
        when(memberRepository.findByTavernIdAndUserId(pub.getId(), playerId)).thenReturn(Optional.empty());
        when(memberRepository.save(any(TavernMember.class))).thenAnswer(inv -> inv.getArgument(0));

        TavernMemberResult pending = membershipService.requestJoin(playerId, pub.getId(), new JoinTavernCommand(null));
        assertThat(pending.status()).isEqualTo(MembershipStatus.PENDING);
        assertThat(pending.role()).isEqualTo(TavernRole.DRUNKARD);

        TavernMember pendingDomain = TavernMember.createJoinRequest(pub.getId(), playerId, now);
        when(tavernRepository.findByIdForUpdate(pub.getId())).thenReturn(Optional.of(pub));
        when(memberRepository.findByTavernIdAndUserId(pub.getId(), ownerId)).thenReturn(Optional.of(barkeeper));
        when(memberRepository.findById(pendingDomain.getId())).thenReturn(Optional.of(pendingDomain));
        when(memberRepository.countApprovedCollaborators(pub.getId())).thenReturn(0L);

        TavernMemberResult approved = membershipService.approveMember(ownerId, pub.getId(), pendingDomain.getId());
        assertThat(approved.status()).isEqualTo(MembershipStatus.APPROVED);
        assertThat(approved.role()).isEqualTo(TavernRole.DRUNKARD);
    }

    @Test
    @DisplayName("PRIVATE Tavern join rejects invalid inviteCode with InvalidInviteCodeException")
    void joinPrivateTavernInvalidInviteCode() {
        UUID ownerId = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern priv = Tavern.create("Private", null, ownerId, TavernVisibility.PRIVATE, "valid-code", now);

        when(tavernRepository.findById(priv.getId())).thenReturn(Optional.of(priv));

        assertThatThrownBy(() -> membershipService.requestJoin(playerId, priv.getId(), new JoinTavernCommand("bad-code")))
                .isInstanceOf(InvalidInviteCodeException.class);
    }

    @Test
    @DisplayName("TE-03: Approving 101st collaborator throws TavernCapacityExceededException")
    void approving101stCollaboratorThrows422() {
        UUID ownerId = UUID.randomUUID();
        UUID playerId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern pub = Tavern.create("Full Tavern", null, ownerId, TavernVisibility.PUBLIC, null, now);
        TavernMember barkeeper = TavernMember.createBarkeeper(pub.getId(), ownerId, now);
        TavernMember pending = TavernMember.createJoinRequest(pub.getId(), playerId, now);

        when(tavernRepository.findByIdForUpdate(pub.getId())).thenReturn(Optional.of(pub));
        when(memberRepository.findByTavernIdAndUserId(pub.getId(), ownerId)).thenReturn(Optional.of(barkeeper));
        when(memberRepository.findById(pending.getId())).thenReturn(Optional.of(pending));
        when(memberRepository.countApprovedCollaborators(pub.getId())).thenReturn(100L);

        assertThatThrownBy(() -> membershipService.approveMember(ownerId, pub.getId(), pending.getId()))
                .isInstanceOf(TavernCapacityExceededException.class);
    }

    @Test
    @DisplayName("TE-05: Drunkard cannot self-approve or self-promote")
    void drunkardCannotSelfApproveOrSelfPromote() {
        UUID playerId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern pub = Tavern.create("Inn", null, UUID.randomUUID(), TavernVisibility.PUBLIC, null, now);
        TavernMember pending = TavernMember.createJoinRequest(pub.getId(), playerId, now);

        when(tavernRepository.findByIdForUpdate(pub.getId())).thenReturn(Optional.of(pub));
        when(memberRepository.findByTavernIdAndUserId(pub.getId(), playerId)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> membershipService.approveMember(playerId, pub.getId(), pending.getId()))
                .isInstanceOf(TavernAccessDeniedException.class);

        when(tavernRepository.findById(pub.getId())).thenReturn(Optional.of(pub));
        assertThatThrownBy(() -> membershipService.promoteToWaiter(playerId, pub.getId(), pending.getId()))
                .isInstanceOf(TavernAccessDeniedException.class);
    }

    @Test
    @DisplayName("TP-03 & TP-08: Promote to WAITER, remove collaborator, and voluntary leave")
    void promoteRemoveAndLeave() {
        UUID ownerId = UUID.randomUUID();
        UUID waiterId = UUID.randomUUID();
        UUID drunkardId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern pub = Tavern.create("Inn", null, ownerId, TavernVisibility.PUBLIC, null, now);
        TavernMember barkeeper = TavernMember.createBarkeeper(pub.getId(), ownerId, now);
        TavernMember waiter = TavernMember.createJoinRequest(pub.getId(), waiterId, now);
        waiter.approve(now);
        TavernMember drunkard = TavernMember.createJoinRequest(pub.getId(), drunkardId, now);
        drunkard.approve(now);

        when(tavernRepository.findById(pub.getId())).thenReturn(Optional.of(pub));
        when(memberRepository.findByTavernIdAndUserId(pub.getId(), ownerId)).thenReturn(Optional.of(barkeeper));
        when(memberRepository.findById(waiter.getId())).thenReturn(Optional.of(waiter));
        when(memberRepository.save(any(TavernMember.class))).thenAnswer(inv -> inv.getArgument(0));

        TavernMemberResult promoted = membershipService.promoteToWaiter(ownerId, pub.getId(), waiter.getId());
        assertThat(promoted.role()).isEqualTo(TavernRole.WAITER);

        // Waiter cannot promote Drunkard or demote another Waiter
        when(memberRepository.findByTavernIdAndUserId(pub.getId(), waiterId)).thenReturn(Optional.of(waiter));
        when(memberRepository.findById(barkeeper.getId())).thenReturn(Optional.of(barkeeper));
        assertThatThrownBy(() -> membershipService.promoteToWaiter(waiterId, pub.getId(), drunkard.getId()))
                .isInstanceOf(TavernAccessDeniedException.class);
        assertThatThrownBy(() -> membershipService.demoteToDrunkard(waiterId, pub.getId(), waiter.getId()))
                .isInstanceOf(TavernAccessDeniedException.class);

        // Waiter cannot remove Barkeeper
        assertThatThrownBy(() -> membershipService.removeMember(waiterId, pub.getId(), barkeeper.getId()))
                .isInstanceOf(TavernAccessDeniedException.class);

        // Waiter can remove Drunkard
        when(memberRepository.findById(drunkard.getId())).thenReturn(Optional.of(drunkard));
        membershipService.removeMember(waiterId, pub.getId(), drunkard.getId());
        verify(memberRepository).delete(drunkard);

        // Drunkard can voluntarily leave
        when(memberRepository.findByTavernIdAndUserId(pub.getId(), drunkardId)).thenReturn(Optional.of(drunkard));
        membershipService.leaveTavern(drunkardId, pub.getId());
    }
}
