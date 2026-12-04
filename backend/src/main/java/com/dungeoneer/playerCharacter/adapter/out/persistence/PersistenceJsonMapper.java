package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Shared thread-safe ObjectMapper instances for JPA persistence entity JSON conversions.
 */
final class PersistenceJsonMapper {

    static final ObjectMapper INSTANCE = new ObjectMapper();

    static final ObjectMapper LENIENT = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true)
            .configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS, true);

    private PersistenceJsonMapper() {
    }
}
