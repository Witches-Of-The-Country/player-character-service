package com.dungeoneer.tavern.adapter.out.persistence;

import com.dungeoneer.TestcontainersConfiguration;
import com.dungeoneer.tavern.domain.model.Tavern;
import com.dungeoneer.tavern.domain.model.TavernMember;
import com.dungeoneer.tavern.domain.model.TavernVisibility;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TavernPersistenceAdapter.class, TavernMemberPersistenceAdapter.class})
class TavernPersistenceAdapterTest {

    @Autowired
    private TavernPersistenceAdapter tavernAdapter;

    @Autowired
    private TavernMemberPersistenceAdapter memberAdapter;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("TP-05: Flyway V41 adds tavern_id, moderation_status, module_tag, deleted_at across reference tables")
    void flywayV41ExtendsReferenceTables() {
        Number count = (Number) entityManager.createNativeQuery("""
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'player_character'
                  AND table_name IN ('spells', 'feats', 'items', 'archetypes', 'subclasses', 'lineages', 'backgrounds', 'status_effects')
                  AND column_name IN ('tavern_id', 'moderation_status', 'module_tag', 'deleted_at')
                """).getSingleResult();

        assertThat(count.longValue()).isEqualTo(32L);
    }

    @Test
    @DisplayName("TP-04 & Collaborator Count: Saves Tavern/Members, counts only APPROVED WAITER/DRUNKARD, and filters soft-deleted Taverns")
    void savesMembersCountsCollaboratorsAndFiltersSoftDeleted() {
        UUID ownerId = UUID.randomUUID();
        UUID waiterId = UUID.randomUUID();
        UUID drunkardId = UUID.randomUUID();
        UUID pendingId = UUID.randomUUID();
        Instant now = Instant.now();

        Tavern tavern = Tavern.create("The Rusty Dragon", "Sandpoint tavern", ownerId, TavernVisibility.PUBLIC, null, now);
        tavernAdapter.save(tavern);

        TavernMember barkeeper = TavernMember.createBarkeeper(tavern.getId(), ownerId, now);
        TavernMember waiter = TavernMember.createJoinRequest(tavern.getId(), waiterId, now);
        waiter.approve(now);
        waiter.promoteToWaiter(now);
        TavernMember drunkard = TavernMember.createJoinRequest(tavern.getId(), drunkardId, now);
        drunkard.approve(now);
        TavernMember pending = TavernMember.createJoinRequest(tavern.getId(), pendingId, now);

        memberAdapter.save(barkeeper);
        memberAdapter.save(waiter);
        memberAdapter.save(drunkard);
        memberAdapter.save(pending);
        entityManager.flush();
        entityManager.clear();

        assertThat(memberAdapter.countApprovedCollaborators(tavern.getId())).isEqualTo(2L);
        assertThat(tavernAdapter.findAllPublic()).extracting(Tavern::getId).contains(tavern.getId());
        assertThat(tavernAdapter.findByMemberUserId(waiterId)).extracting(Tavern::getId).contains(tavern.getId());
        assertThat(tavernAdapter.findByMemberUserId(pendingId)).extracting(Tavern::getId).doesNotContain(tavern.getId());
        assertThat(tavernAdapter.findByIdForUpdate(tavern.getId())).isPresent();

        tavern.softDelete(now.plusSeconds(10));
        tavernAdapter.save(tavern);
        entityManager.flush();
        entityManager.clear();

        assertThat(tavernAdapter.findById(tavern.getId())).isEmpty();
        assertThat(tavernAdapter.findByIdForUpdate(tavern.getId())).isEmpty();
        assertThat(tavernAdapter.findAllPublic()).extracting(Tavern::getId).doesNotContain(tavern.getId());
    }
}
