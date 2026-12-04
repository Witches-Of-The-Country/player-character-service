package com.dungeoneer.tavern.domain.model;

import com.dungeoneer.tavern.domain.exception.TavernConflictException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TavernMemberTest {

    @Test
    @DisplayName("Barkeeper starts APPROVED with full management and delete rights")
    void barkeeperRights() {
        UUID tavernId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Instant now = Instant.now();

        TavernMember barkeeper = TavernMember.createBarkeeper(tavernId, userId, now);

        assertThat(barkeeper.isBarkeeper()).isTrue();
        assertThat(barkeeper.isApproved()).isTrue();
        assertThat(barkeeper.canManageTavern()).isTrue();
        assertThat(barkeeper.canDeleteTavern()).isTrue();
        assertThat(barkeeper.isCollaborator()).isFalse();
    }

    @Test
    @DisplayName("Join request starts PENDING DRUNKARD, can be approved, promoted to WAITER, and demoted")
    void joinRequestLifecycle() {
        UUID tavernId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Instant t0 = Instant.now();

        TavernMember member = TavernMember.createJoinRequest(tavernId, userId, t0);
        assertThat(member.isPending()).isTrue();
        assertThat(member.isDrunkard()).isTrue();
        assertThat(member.canManageTavern()).isFalse();

        member.approve(t0.plusSeconds(10));
        assertThat(member.isApproved()).isTrue();
        assertThat(member.isCollaborator()).isTrue();
        assertThat(member.canManageTavern()).isFalse();

        member.promoteToWaiter(t0.plusSeconds(20));
        assertThat(member.isWaiter()).isTrue();
        assertThat(member.canManageTavern()).isTrue();
        assertThat(member.canDeleteTavern()).isFalse();
        assertThat(member.isCollaborator()).isTrue();

        member.demoteToDrunkard(t0.plusSeconds(30));
        assertThat(member.isDrunkard()).isTrue();
        assertThat(member.canManageTavern()).isFalse();
    }

    @Test
    @DisplayName("Invalid state transitions throw TavernConflictException")
    void invalidTransitionsThrowConflict() {
        UUID tavernId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Instant now = Instant.now();

        TavernMember member = TavernMember.createJoinRequest(tavernId, userId, now);
        assertThatThrownBy(() -> member.promoteToWaiter(now)).isInstanceOf(TavernConflictException.class);

        member.reject(now);
        assertThat(member.getStatus()).isEqualTo(MembershipStatus.REJECTED);
        assertThatThrownBy(() -> member.approve(now)).isInstanceOf(TavernConflictException.class);

        member.resubmitJoinRequest(now);
        assertThat(member.isPending()).isTrue();
    }
}
