package com.dungeoneer.playerCharacter.application.service;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

final class ReferenceBatchHelper {

    private ReferenceBatchHelper() {
    }

    static <T> Map<UUID, T> resolve(
            Collection<UUID> ids,
            Function<Collection<UUID>, Map<UUID, T>> batchFinder,
            Function<UUID, Optional<T>> singleFinder
    ) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, T> batch = batchFinder.apply(ids);
        if (batch != null && !batch.isEmpty()) {
            return batch;
        }
        // Fallback for unit-test mocks that only stub single-ID lookup methods
        Map<UUID, T> fallback = new LinkedHashMap<>();
        for (UUID id : ids) {
            if (id != null && !fallback.containsKey(id)) {
                singleFinder.apply(id).ifPresent(val -> fallback.put(id, val));
            }
        }
        return fallback;
    }
}
