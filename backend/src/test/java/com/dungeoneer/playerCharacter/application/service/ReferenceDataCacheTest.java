package com.dungeoneer.playerCharacter.application.service;

import com.dungeoneer.core.config.CacheConfig;
import com.dungeoneer.playerCharacter.application.dto.CursorPageResponse;
import com.dungeoneer.playerCharacter.application.dto.ItemDto;
import com.dungeoneer.playerCharacter.application.port.in.GetReferenceDataUseCase;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
import com.dungeoneer.playerCharacter.domain.model.Item;
import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(classes = {CacheConfig.class, ReferenceDataCacheTest.TestConfig.class})
class ReferenceDataCacheTest {

    @Configuration
    static class TestConfig {
        @Bean
        ReferenceDataRepository referenceDataRepository() {
            return Mockito.mock(ReferenceDataRepository.class);
        }

        @Bean
        ReferenceDataService referenceDataService(ReferenceDataRepository repository) {
            return new ReferenceDataService(repository);
        }
    }

    @Autowired
    private GetReferenceDataUseCase referenceDataService;

    @Autowired
    private ReferenceDataRepository referenceDataRepository;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void resetMocksAndCache() {
        Mockito.reset(referenceDataRepository);
        cacheManager.getCacheNames().forEach(name -> {
            var cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        });
    }

    @Test
    @DisplayName("TP-03: Repeated getItems with same arguments hits Caffeine cache without calling repository again")
    void shouldServeRepeatedCatalogQueriesFromCaffeineCache() {
        Item sword = new Item(
                UUID.randomUUID(), Ruleset.SRD_2014, "longsword", "Longsword", "Espada Longa",
                "WEAPON", "Arma", "COMMON", false, "15 gp", "1.5 kg", "", "SRD", null, null
        );
        when(referenceDataRepository.findItemsWithCursor(
                eq(Ruleset.SRD_2014), eq(null), eq(null), eq(null), eq(null), eq(null), anyInt(), eq(null)))
                .thenReturn(List.of(sword));

        CursorPageResponse<ItemDto> first = referenceDataService.getItems(null, 20, null, Ruleset.SRD_2014, null, null, null);
        CursorPageResponse<ItemDto> second = referenceDataService.getItems(null, 20, null, Ruleset.SRD_2014, null, null, null);

        assertThat(first.items()).hasSize(1);
        assertThat(second.items()).hasSize(1);
        verify(referenceDataRepository, times(1)).findItemsWithCursor(
                eq(Ruleset.SRD_2014), eq(null), eq(null), eq(null), eq(null), eq(null), anyInt(), eq(null));
    }

    @Test
    @DisplayName("TE-01: Cache key partitions by ownerId so User B never receives User A's homebrew items")
    void shouldIsolateCacheEntriesByOwnerId() {
        UUID userA = UUID.randomUUID();
        UUID userB = UUID.randomUUID();

        Item userAItem = new Item(
                UUID.randomUUID(), Ruleset.HOMEBREW, "hb-blade", "HB Blade", "Lâmina HB",
                "WEAPON", "Arma", "RARE", false, "100 gp", "1 kg", "", "HOMEBREW", userA, null
        );
        when(referenceDataRepository.findItemsWithCursor(
                eq(Ruleset.HOMEBREW), eq(null), eq(null), eq(null), eq(null), eq(null), anyInt(), eq(userA)))
                .thenReturn(List.of(userAItem));
        when(referenceDataRepository.findItemsWithCursor(
                eq(Ruleset.HOMEBREW), eq(null), eq(null), eq(null), eq(null), eq(null), anyInt(), eq(userB)))
                .thenReturn(List.of());

        CursorPageResponse<ItemDto> resA = referenceDataService.getItems(null, 20, null, Ruleset.HOMEBREW, null, null, userA);
        CursorPageResponse<ItemDto> resB = referenceDataService.getItems(null, 20, null, Ruleset.HOMEBREW, null, null, userB);

        assertThat(resA.items()).hasSize(1);
        assertThat(resB.items()).isEmpty();
        verify(referenceDataRepository, times(1)).findItemsWithCursor(any(), any(), any(), any(), any(), any(), anyInt(), eq(userA));
        verify(referenceDataRepository, times(1)).findItemsWithCursor(any(), any(), any(), any(), any(), any(), anyInt(), eq(userB));
    }
}
