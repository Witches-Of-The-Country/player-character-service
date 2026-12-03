package com.dungeoneer.playerCharacter.application.dto;

import com.dungeoneer.playerCharacter.adapter.out.persistence.SpellJpaEntity;
import com.dungeoneer.playerCharacter.domain.model.Spell;
import com.dungeoneer.playerCharacter.domain.model.SpellMechanics;

import java.util.List;
import java.util.UUID;

public record SpellDto(
        UUID id,
        String ruleset,
        String slug,
        String nameEn,
        String name,
        int level,
        String school,
        String castingTime,
        String rangeArea,
        String components,
        String duration,
        String description,
        String source,
        SpellMechanics mechanicalProperties,
        List<SpellStatusEffectDto> statusEffects
) {
    public SpellDto {
        mechanicalProperties = mechanicalProperties != null ? mechanicalProperties : SpellMechanics.empty();
        statusEffects = statusEffects != null ? List.copyOf(statusEffects) : List.of();
    }

    public SpellDto(
            UUID id,
            String ruleset,
            String slug,
            String nameEn,
            String name,
            int level,
            String school,
            String castingTime,
            String rangeArea,
            String components,
            String duration,
            String description,
            String source
    ) {
        this(id, ruleset, slug, nameEn, name, level, school, castingTime, rangeArea, components, duration, description, source, SpellMechanics.empty(), List.of());
    }

    public static SpellDto fromEntity(SpellJpaEntity entity) {
        return fromEntity(entity, List.of());
    }

    public static SpellDto fromEntity(SpellJpaEntity entity, List<SpellStatusEffectDto> statusEffects) {
        return new SpellDto(
                entity.getId(),
                entity.getRuleset() != null ? entity.getRuleset().name() : null,
                entity.getSlug(),
                entity.getNameEn(),
                entity.getName(),
                entity.getLevel(),
                entity.getSchool(),
                entity.getCastingTime(),
                entity.getRangeArea(),
                entity.getComponents(),
                entity.getDuration(),
                entity.getDescription(),
                entity.getSource(),
                SpellJpaEntity.deserializeMechanics(entity.getMechanicalProperties()),
                statusEffects
        );
    }

    public static SpellDto fromDomain(Spell spell) {
        return fromDomain(spell, List.of());
    }

    public static SpellDto fromDomain(Spell spell, List<SpellStatusEffectDto> statusEffects) {
        return new SpellDto(
                spell.getId(),
                spell.getRuleset() != null ? spell.getRuleset().name() : null,
                spell.getSlug(),
                spell.getNameEn(),
                spell.getName(),
                spell.getLevel(),
                spell.getSchool(),
                spell.getCastingTime(),
                spell.getRangeArea(),
                spell.getComponents(),
                spell.getDuration(),
                spell.getDescription(),
                spell.getSource(),
                spell.getMechanics(),
                statusEffects
        );
    }
}
