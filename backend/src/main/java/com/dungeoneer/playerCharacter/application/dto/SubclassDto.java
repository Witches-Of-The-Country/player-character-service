package com.dungeoneer.playerCharacter.application.dto;

import com.dungeoneer.playerCharacter.domain.model.Subclass;

import java.util.UUID;

public record SubclassDto(
        UUID id,
        UUID archetypeId,
        String ruleset,
        String slug,
        String nameEn,
        String name,
        String description,
        String source,
        String spellcastingType,
        String spellcastingAbility,
        String spellPreparationType
) {
    public SubclassDto(
            UUID id,
            UUID archetypeId,
            String ruleset,
            String slug,
            String nameEn,
            String name,
            String description,
            String source
    ) {
        this(id, archetypeId, ruleset, slug, nameEn, name, description, source, null, null, null);
    }

    public static SubclassDto fromDomain(Subclass subclass) {
        return new SubclassDto(
                subclass.getId(),
                subclass.getArchetypeId(),
                subclass.getRuleset() != null ? subclass.getRuleset().name() : null,
                subclass.getSlug(),
                subclass.getNameEn(),
                subclass.getName(),
                subclass.getDescription(),
                subclass.getSource(),
                subclass.getSpellcastingType() != null ? subclass.getSpellcastingType().name() : null,
                subclass.getSpellcastingAbility(),
                subclass.getSpellPreparationType() != null ? subclass.getSpellPreparationType().name() : null
        );
    }
}
