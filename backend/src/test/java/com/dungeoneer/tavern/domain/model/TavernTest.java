package com.dungeoneer.tavern.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TavernTest {

    @Test
    @DisplayName("Creates PUBLIC and PRIVATE Taverns with valid invariants")
    void createsPublicAndPrivateTaverns() {
        UUID ownerId = UUID.randomUUID();
        Instant now = Instant.now();

        Tavern pub = Tavern.create("  The Prancing Pony  ", "  Cozy inn  ", ownerId, TavernVisibility.PUBLIC, null, now);
        assertThat(pub.getName()).isEqualTo("The Prancing Pony");
        assertThat(pub.getDescription()).isEqualTo("Cozy inn");
        assertThat(pub.isPublic()).isTrue();
        assertThat(pub.isPrivate()).isFalse();
        assertThat(pub.isDeleted()).isFalse();

        Tavern priv = Tavern.create("Secret Sanctum", null, ownerId, TavernVisibility.PRIVATE, "secret-code-123", now);
        assertThat(priv.isPrivate()).isTrue();
        assertThat(priv.matchesInviteCode("secret-code-123")).isTrue();
        assertThat(priv.matchesInviteCode("wrong")).isFalse();
    }

    @Test
    @DisplayName("Rejects PRIVATE Tavern without inviteCode or blank name")
    void validatesInvariants() {
        UUID ownerId = UUID.randomUUID();
        Instant now = Instant.now();

        assertThatThrownBy(() -> Tavern.create("Private", null, ownerId, TavernVisibility.PRIVATE, " ", now))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Tavern.create("   ", null, ownerId, TavernVisibility.PUBLIC, null, now))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Tavern.create("A".repeat(121), null, ownerId, TavernVisibility.PUBLIC, null, now))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Updates metadata, regenerates invite code, and soft-deletes")
    void updatesAndSoftDeletes() {
        UUID ownerId = UUID.randomUUID();
        Instant t0 = Instant.parse("2026-12-04T00:00:00Z");
        Instant t1 = t0.plusSeconds(60);
        Instant t2 = t0.plusSeconds(120);

        Tavern tavern = Tavern.create("Old Name", "Desc", ownerId, TavernVisibility.PUBLIC, null, t0);
        tavern.updateMetadata("New Name", "New Desc", TavernVisibility.PRIVATE, "inv-1", t1);

        assertThat(tavern.getName()).isEqualTo("New Name");
        assertThat(tavern.isPrivate()).isTrue();
        assertThat(tavern.getInviteCode()).isEqualTo("inv-1");

        tavern.regenerateInviteCode("inv-2", t2);
        assertThat(tavern.matchesInviteCode("inv-1")).isFalse();
        assertThat(tavern.matchesInviteCode("inv-2")).isTrue();

        tavern.softDelete(t2);
        assertThat(tavern.isDeleted()).isTrue();
        assertThat(tavern.getDeletedAt()).isEqualTo(t2);
    }
}
