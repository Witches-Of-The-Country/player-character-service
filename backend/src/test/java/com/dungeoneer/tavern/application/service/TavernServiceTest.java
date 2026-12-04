package com.dungeoneer.tavern.application.service;

import com.dungeoneer.tavern.application.dto.CreateTavernCommand;
import com.dungeoneer.tavern.application.dto.TavernResult;
import com.dungeoneer.tavern.application.dto.UpdateTavernCommand;
import com.dungeoneer.tavern.application.port.out.TavernMemberRepositoryPort;
import com.dungeoneer.tavern.application.port.out.TavernRepositoryPort;
import com.dungeoneer.tavern.domain.exception.InvalidInviteCodeException;
import com.dungeoneer.tavern.domain.exception.TavernAccessDeniedException;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TavernServiceTest {

    @Mock
    private TavernRepositoryPort tavernRepository;

    @Mock
    private TavernMemberRepositoryPort memberRepository;

    private InviteCodeGenerator inviteCodeGenerator;
    private TavernService tavernService;

    @BeforeEach
    void setUp() {
        inviteCodeGenerator = new InviteCodeGenerator();
        tavernService = new TavernService(tavernRepository, memberRepository, inviteCodeGenerator);
    }

    @Test
    @DisplayName("TP-01: DUNGEON_MASTER creates PUBLIC and PRIVATE Taverns with BARKEEPER role")
    void createTavernAsDungeonMaster() {
        UUID dmId = UUID.randomUUID();
        when(tavernRepository.save(any(Tavern.class))).thenAnswer(inv -> inv.getArgument(0));
        when(memberRepository.save(any(TavernMember.class))).thenAnswer(inv -> inv.getArgument(0));

        TavernResult pub = tavernService.createTavern(
                dmId,
                Set.of("PLAYER", "DUNGEON_MASTER"),
                new CreateTavernCommand("Public Inn", "Open to all", TavernVisibility.PUBLIC)
        );
        assertThat(pub.visibility()).isEqualTo(TavernVisibility.PUBLIC);
        assertThat(pub.myRole()).isEqualTo(TavernRole.BARKEEPER);
        assertThat(pub.inviteCode()).isNull();

        TavernResult priv = tavernService.createTavern(
                dmId,
                Set.of("DUNGEON_MASTER"),
                new CreateTavernCommand("Private Sanctum", "Invite only", TavernVisibility.PRIVATE)
        );
        assertThat(priv.visibility()).isEqualTo(TavernVisibility.PRIVATE);
        assertThat(priv.inviteCode()).isNotBlank();
    }

    @Test
    @DisplayName("TE-01: Non-DUNGEON_MASTER cannot create Tavern")
    void createTavernWithoutDungeonMasterThrows403() {
        UUID playerId = UUID.randomUUID();

        assertThatThrownBy(() -> tavernService.createTavern(
                playerId,
                Set.of("PLAYER"),
                new CreateTavernCommand("Forbidden", null, TavernVisibility.PUBLIC)
        )).isInstanceOf(TavernAccessDeniedException.class);
    }

    @Test
    @DisplayName("TE-06: Barkeeper who toggled DM off can still manage existing Tavern")
    void barkeeperWithoutDmRoleCanUpdateExistingTavern() {
        UUID barkeeperId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern tavern = Tavern.create("Old Tavern", "Desc", barkeeperId, TavernVisibility.PUBLIC, null, now);
        TavernMember barkeeper = TavernMember.createBarkeeper(tavern.getId(), barkeeperId, now);

        when(tavernRepository.findById(tavern.getId())).thenReturn(Optional.of(tavern));
        when(memberRepository.findByTavernIdAndUserId(tavern.getId(), barkeeperId)).thenReturn(Optional.of(barkeeper));
        when(tavernRepository.save(any(Tavern.class))).thenAnswer(inv -> inv.getArgument(0));
        when(memberRepository.countApprovedCollaborators(tavern.getId())).thenReturn(2L);

        TavernResult updated = tavernService.updateTavern(
                barkeeperId,
                tavern.getId(),
                new UpdateTavernCommand("Updated Tavern", "New Desc", TavernVisibility.PRIVATE)
        );

        assertThat(updated.name()).isEqualTo("Updated Tavern");
        assertThat(updated.visibility()).isEqualTo(TavernVisibility.PRIVATE);
        assertThat(updated.inviteCode()).isNotBlank();
    }

    @Test
    @DisplayName("TP-07: Barkeeper or Waiter can regenerate inviteCode")
    void regenerateInviteCodeSucceedsForWaiter() {
        UUID ownerId = UUID.randomUUID();
        UUID waiterId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern tavern = Tavern.create("Secret", null, ownerId, TavernVisibility.PRIVATE, "old-code", now);
        TavernMember waiter = TavernMember.createJoinRequest(tavern.getId(), waiterId, now);
        waiter.approve(now);
        waiter.promoteToWaiter(now);

        when(tavernRepository.findById(tavern.getId())).thenReturn(Optional.of(tavern));
        when(memberRepository.findByTavernIdAndUserId(tavern.getId(), waiterId)).thenReturn(Optional.of(waiter));
        when(tavernRepository.save(any(Tavern.class))).thenAnswer(inv -> inv.getArgument(0));

        TavernResult result = tavernService.regenerateInviteCode(waiterId, tavern.getId());
        assertThat(result.inviteCode()).isNotBlank().isNotEqualTo("old-code");
    }

    @Test
    @DisplayName("TE-04 & TP-04: Waiter cannot delete Tavern; Barkeeper soft-deletes Tavern")
    void deleteTavernPermissions() {
        UUID ownerId = UUID.randomUUID();
        UUID waiterId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern tavern = Tavern.create("To Delete", null, ownerId, TavernVisibility.PUBLIC, null, now);
        TavernMember barkeeper = TavernMember.createBarkeeper(tavern.getId(), ownerId, now);
        TavernMember waiter = TavernMember.createJoinRequest(tavern.getId(), waiterId, now);
        waiter.approve(now);
        waiter.promoteToWaiter(now);

        when(tavernRepository.findById(tavern.getId())).thenReturn(Optional.of(tavern));
        when(memberRepository.findByTavernIdAndUserId(tavern.getId(), waiterId)).thenReturn(Optional.of(waiter));
        when(memberRepository.findByTavernIdAndUserId(tavern.getId(), ownerId)).thenReturn(Optional.of(barkeeper));

        assertThatThrownBy(() -> tavernService.deleteTavern(waiterId, tavern.getId()))
                .isInstanceOf(TavernAccessDeniedException.class);

        tavernService.deleteTavern(ownerId, tavern.getId());
        assertThat(tavern.isDeleted()).isTrue();
        verify(tavernRepository).save(tavern);
    }

    @Test
    @DisplayName("Private Tavern details reject invalid inviteCode with InvalidInviteCodeException and hide code from non-managers")
    void privateTavernDetailsCheckInviteCode() {
        UUID ownerId = UUID.randomUUID();
        UUID guestId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern tavern = Tavern.create("Private", null, ownerId, TavernVisibility.PRIVATE, "valid-code", now);

        when(tavernRepository.findById(tavern.getId())).thenReturn(Optional.of(tavern));
        when(memberRepository.findByTavernIdAndUserId(tavern.getId(), guestId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tavernService.getTavernDetails(guestId, tavern.getId(), "wrong-code"))
                .isInstanceOf(InvalidInviteCodeException.class);

        assertThatThrownBy(() -> tavernService.getTavernDetails(guestId, tavern.getId(), null))
                .isInstanceOf(TavernAccessDeniedException.class);

        TavernResult allowed = tavernService.getTavernDetails(guestId, tavern.getId(), "valid-code");
        assertThat(allowed.name()).isEqualTo("Private");
        assertThat(allowed.inviteCode()).isNull();
    }

    @Test
    @DisplayName("TP-06: Lists public Taverns and user Taverns")
    void listsPublicAndMyTaverns() {
        UUID userId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern pub = Tavern.create("Public", null, userId, TavernVisibility.PUBLIC, null, now);

        when(tavernRepository.findAllPublic()).thenReturn(List.of(pub));
        when(tavernRepository.findByMemberUserId(userId)).thenReturn(List.of(pub));
        when(memberRepository.findByTavernIdsAndUserId(List.of(pub.getId()), userId)).thenReturn(java.util.Map.of());
        when(memberRepository.countApprovedCollaboratorsByTavernIds(List.of(pub.getId()))).thenReturn(java.util.Map.of());

        assertThat(tavernService.listPublicTaverns(userId)).hasSize(1);
        assertThat(tavernService.listMyTaverns(userId)).hasSize(1);
    }

    @Test
    @DisplayName("Only Barkeeper can update Tavern visibility; Waiter and Drunkard are rejected")
    void updateVisibilityRestrictedToBarkeeper() {
        UUID ownerId = UUID.randomUUID();
        UUID waiterId = UUID.randomUUID();
        UUID drunkardId = UUID.randomUUID();
        Instant now = Instant.now();
        Tavern tavern = Tavern.create("Public Inn", "Desc", ownerId, TavernVisibility.PUBLIC, null, now);
        TavernMember barkeeper = TavernMember.createBarkeeper(tavern.getId(), ownerId, now);
        TavernMember waiter = TavernMember.createJoinRequest(tavern.getId(), waiterId, now);
        waiter.approve(now);
        waiter.promoteToWaiter(now);
        TavernMember drunkard = TavernMember.createJoinRequest(tavern.getId(), drunkardId, now);
        drunkard.approve(now);

        when(tavernRepository.findById(tavern.getId())).thenReturn(Optional.of(tavern));
        when(memberRepository.findByTavernIdAndUserId(tavern.getId(), waiterId)).thenReturn(Optional.of(waiter));
        when(memberRepository.findByTavernIdAndUserId(tavern.getId(), drunkardId)).thenReturn(Optional.of(drunkard));
        when(memberRepository.findByTavernIdAndUserId(tavern.getId(), ownerId)).thenReturn(Optional.of(barkeeper));
        when(tavernRepository.save(any(Tavern.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> tavernService.updateVisibility(waiterId, tavern.getId(), TavernVisibility.PRIVATE))
                .isInstanceOf(TavernAccessDeniedException.class);
        assertThatThrownBy(() -> tavernService.updateVisibility(drunkardId, tavern.getId(), TavernVisibility.PRIVATE))
                .isInstanceOf(TavernAccessDeniedException.class);
        assertThatThrownBy(() -> tavernService.updateTavern(waiterId, tavern.getId(),
                new com.dungeoneer.tavern.application.dto.UpdateTavernCommand("New Name", "Desc", TavernVisibility.PRIVATE)))
                .isInstanceOf(TavernAccessDeniedException.class);

        TavernResult madePrivate = tavernService.updateVisibility(ownerId, tavern.getId(), TavernVisibility.PRIVATE);
        assertThat(madePrivate.visibility()).isEqualTo(TavernVisibility.PRIVATE);
        assertThat(madePrivate.inviteCode()).isNotBlank();

        String generatedCode = madePrivate.inviteCode();
        TavernResult madePublic = tavernService.updateVisibility(ownerId, tavern.getId(), TavernVisibility.PUBLIC);
        assertThat(madePublic.visibility()).isEqualTo(TavernVisibility.PUBLIC);
        assertThat(madePublic.inviteCode()).isEqualTo(generatedCode);
    }
}
