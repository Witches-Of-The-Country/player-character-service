package com.dungeoneer.tavern.adapter.out.persistence;

import com.dungeoneer.TestcontainersConfiguration;
import com.dungeoneer.playerCharacter.adapter.out.persistence.ReferenceDataPersistenceAdapter;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.playerCharacter.domain.model.Spell;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import com.dungeoneer.tavern.domain.model.Tavern;
import com.dungeoneer.tavern.domain.model.TavernVisibility;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TavernPersistenceAdapter.class, ReferenceDataPersistenceAdapter.class})
class TavernHomebrewIntegrationTest {

    @Autowired
    private TavernPersistenceAdapter tavernAdapter;

    @Autowired
    private ReferenceDataRepository referenceRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("SRD Encyclopedia excludes HOMEBREW; Tavern catalog filters by moduleTag; TP-05 soft-delete preserves hydration lookup")
    void srdSegregationModuleTagAndSoftDeleteHydration() {
        UUID ownerId = UUID.randomUUID();
        Instant now = Instant.now();

        Tavern tavern = Tavern.create("Barovia Archive", "Ravenloft", ownerId, TavernVisibility.PUBLIC, null, now);
        tavernAdapter.save(tavern);

        UUID spellId = UUID.randomUUID();
        Spell strahdSpell = new Spell(
                spellId, Ruleset.HOMEBREW, "nevoa-de-barovia-" + spellId.toString().substring(0, 6),
                "Barovian Mist", "Névoa de Baróvia", 2, "CONJURATION", "1 ação", "18m", "V,S", "1 min",
                "Invoca névoa sombria", "HOMEBREW", ownerId, null,
                tavern.getId(), ModerationStatus.PUBLISHED, "Curse of Strahd", null
        );
        referenceRepository.saveSpell(strahdSpell);
        entityManager.flush();
        entityManager.clear();

        // 1. Official encyclopedia excludes HOMEBREW even when queried with ownerId
        assertThat(referenceRepository.findSpellsWithCursor(null, null, null, "Névoa de Baróvia", null, null, 20, ownerId))
                .extracting(s -> s.getId())
                .doesNotContain(spellId);

        // 2. Tavern modular catalog returns PUBLISHED spell matching moduleTag
        assertThat(referenceRepository.findTavernSpells(List.of(tavern.getId()), ModerationStatus.PUBLISHED, "Curse of Strahd", null, 20))
                .extracting(Spell::getId)
                .containsExactly(spellId);

        // 3. Soft-delete excludes from Tavern catalog, while findSpellById still resolves it for existing character sheet hydration
        Spell softDeleted = new Spell(
                strahdSpell.getId(), strahdSpell.getRuleset(), strahdSpell.getSlug(), strahdSpell.getNameEn(),
                strahdSpell.getName(), strahdSpell.getLevel(), strahdSpell.getSchool(), strahdSpell.getCastingTime(),
                strahdSpell.getRangeArea(), strahdSpell.getComponents(), strahdSpell.getDuration(), strahdSpell.getDescription(),
                strahdSpell.getSource(), strahdSpell.getOwnerId(), strahdSpell.getMechanics(),
                strahdSpell.getTavernId(), strahdSpell.getModerationStatus(), strahdSpell.getModuleTag(), now.plusSeconds(60)
        );
        referenceRepository.saveSpell(softDeleted);
        entityManager.flush();
        entityManager.clear();

        assertThat(referenceRepository.findTavernSpells(List.of(tavern.getId()), ModerationStatus.PUBLISHED, "Curse of Strahd", null, 20))
                .isEmpty();

        assertThat(referenceRepository.findSpellById(spellId))
                .isPresent()
                .get()
                .satisfies(s -> assertThat(s.isDeleted()).isTrue());
    }
}
