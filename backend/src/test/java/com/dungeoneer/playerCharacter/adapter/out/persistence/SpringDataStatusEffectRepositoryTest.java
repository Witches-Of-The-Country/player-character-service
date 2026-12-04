package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.TestcontainersConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class SpringDataStatusEffectRepositoryTest {

    @Autowired
    private SpringDataStatusEffectRepository repository;

    @Test
    @DisplayName("should list status effects when q and ownerId are null without PostgreSQL bytea error")
    void shouldSearchWithNullQueryAndNullOwner() {
        List<StatusEffectJpaEntity> results = repository.searchStatusEffects(
                "SRD_2014",
                null,
                null,
                PageRequest.of(0, 50)
        );

        assertThat(results).isNotEmpty();
        assertThat(results).allMatch(e -> "SRD_2014".equals(e.getRuleset()) && e.getOwnerId() == null);
    }

    @Test
    @DisplayName("should filter status effects case-insensitively by name and name_en and respect owner visibility")
    void shouldFilterByQueryAndOwnerId() {
        UUID ownerA = UUID.randomUUID();
        UUID ownerB = UUID.randomUUID();

        StatusEffectJpaEntity ownedEffect = createHomebrewEffect("SRD_2014", "Queimadura Arcana", "Arcane Burn", ownerA);
        StatusEffectJpaEntity otherOwnerEffect = createHomebrewEffect("SRD_2014", "Queimadura Secreta", "Secret Burn", ownerB);
        repository.saveAll(List.of(ownedEffect, otherOwnerEffect));

        List<StatusEffectJpaEntity> byPortugueseName = repository.searchStatusEffects(
                "SRD_2014",
                ownerA,
                "queimadura",
                PageRequest.of(0, 50)
        );
        assertThat(byPortugueseName)
                .extracting(StatusEffectJpaEntity::getSlug)
                .contains(ownedEffect.getSlug())
                .doesNotContain(otherOwnerEffect.getSlug());

        List<StatusEffectJpaEntity> byEnglishName = repository.searchStatusEffects(
                "SRD_2014",
                ownerA,
                "ARCANE BURN",
                PageRequest.of(0, 50)
        );
        assertThat(byEnglishName)
                .extracting(StatusEffectJpaEntity::getSlug)
                .contains(ownedEffect.getSlug());

        List<StatusEffectJpaEntity> limited = repository.searchStatusEffects(
                "SRD_2014",
                null,
                null,
                PageRequest.of(0, 2)
        );
        assertThat(limited).hasSizeLessThanOrEqualTo(2);
    }

    private StatusEffectJpaEntity createHomebrewEffect(String ruleset, String name, String nameEn, UUID ownerId) {
        StatusEffectJpaEntity entity = new StatusEffectJpaEntity();
        entity.setRuleset(ruleset);
        entity.setSlug(nameEn.toLowerCase().replace(" ", "-") + "-" + UUID.randomUUID().toString().substring(0, 6));
        entity.setName(name);
        entity.setNameEn(nameEn);
        entity.setDescription("Homebrew test status effect");
        entity.setModifiers(Map.of());
        entity.setSource("HOMEBREW");
        entity.setOwnerId(ownerId);
        return entity;
    }
}
