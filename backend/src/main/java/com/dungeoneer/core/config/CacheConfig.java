package com.dungeoneer.core.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(
                "ref-archetypes-by-ruleset",
                "ref-lineages-by-ruleset",
                "ref-backgrounds-by-ruleset",
                "ref-items-cursor",
                "ref-spells-cursor",
                "ref-feats-cursor",
                "ref-archetypes-cursor",
                "ref-lineages-cursor",
                "ref-subclasses-by-archetype",
                "ref-srd-by-id"
        );
        manager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(2000)
                .expireAfterWrite(Duration.ofMinutes(15)));
        return manager;
    }
}
