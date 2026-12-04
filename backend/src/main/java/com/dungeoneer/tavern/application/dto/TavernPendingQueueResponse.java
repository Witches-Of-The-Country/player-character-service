package com.dungeoneer.tavern.application.dto;

import java.util.List;

public record TavernPendingQueueResponse(
        List<TavernHomebrewEntryResponse> spells,
        List<TavernHomebrewEntryResponse> feats,
        List<TavernHomebrewEntryResponse> items,
        List<TavernHomebrewEntryResponse> archetypes,
        List<TavernHomebrewEntryResponse> subclasses,
        List<TavernHomebrewEntryResponse> lineages,
        List<TavernHomebrewEntryResponse> statusEffects
) {
}
