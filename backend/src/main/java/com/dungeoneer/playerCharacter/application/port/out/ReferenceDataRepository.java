package com.dungeoneer.playerCharacter.application.port.out;

import com.dungeoneer.playerCharacter.adapter.out.persistence.FeatJpaEntity;
import com.dungeoneer.playerCharacter.adapter.out.persistence.SpellJpaEntity;
import com.dungeoneer.playerCharacter.application.dto.SpellStatusEffectDto;
import com.dungeoneer.playerCharacter.application.dto.SpellStatusEffectRequest;
import com.dungeoneer.playerCharacter.application.dto.StatusEffectDto;
import com.dungeoneer.playerCharacter.domain.model.Archetype;
import com.dungeoneer.playerCharacter.domain.model.Background;
import com.dungeoneer.playerCharacter.domain.model.Feat;
import com.dungeoneer.playerCharacter.domain.model.Item;
import com.dungeoneer.playerCharacter.domain.model.Lineage;
import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.playerCharacter.domain.model.Spell;
import com.dungeoneer.playerCharacter.domain.model.StatusEffect;
import com.dungeoneer.playerCharacter.domain.model.Subclass;
import com.dungeoneer.tavern.domain.model.ModerationStatus;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public interface ReferenceDataRepository {

    List<Archetype> findArchetypesByRuleset(Ruleset ruleset);

    List<Lineage> findLineagesByRuleset(Ruleset ruleset);

    List<Background> findBackgroundsByRuleset(Ruleset ruleset);

    Optional<Archetype> findArchetypeById(UUID id);

    Optional<Lineage> findLineageById(UUID id);

    Optional<Background> findBackgroundById(UUID id);

    Optional<Spell> findSpellById(UUID id);

    Optional<Item> findItemById(UUID id);

    Optional<Feat> findFeatById(UUID id);

    Optional<Subclass> findSubclassById(UUID id);

    default Map<UUID, Item> findItemsByIds(Collection<UUID> ids) {
        return batchByIdFallback(ids, this::findItemById);
    }

    default Map<UUID, Feat> findFeatsByIds(Collection<UUID> ids) {
        return batchByIdFallback(ids, this::findFeatById);
    }

    default Map<UUID, Archetype> findArchetypesByIds(Collection<UUID> ids) {
        return batchByIdFallback(ids, this::findArchetypeById);
    }

    default Map<UUID, Subclass> findSubclassesByIds(Collection<UUID> ids) {
        return batchByIdFallback(ids, this::findSubclassById);
    }

    default Map<UUID, Lineage> findLineagesByIds(Collection<UUID> ids) {
        return batchByIdFallback(ids, this::findLineageById);
    }

    default Map<UUID, Background> findBackgroundsByIds(Collection<UUID> ids) {
        return batchByIdFallback(ids, this::findBackgroundById);
    }

    private static <T> Map<UUID, T> batchByIdFallback(Collection<UUID> ids, Function<UUID, Optional<T>> singleFinder) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        Map<UUID, T> result = new LinkedHashMap<>();
        for (UUID id : ids) {
            if (id != null && !result.containsKey(id)) {
                singleFinder.apply(id).ifPresent(val -> result.put(id, val));
            }
        }
        return result;
    }

    default List<Subclass> findSubclassesByArchetypeId(UUID archetypeId) {
        return findSubclassesByArchetypeId(archetypeId, null, null);
    }

    List<Subclass> findSubclassesByArchetypeId(UUID archetypeId, Ruleset ruleset, UUID ownerId);

    List<Feat> findArchetypeFeats(UUID archetypeId, int unlockLevel);

    List<Feat> findSubclassFeats(UUID subclassId, int unlockLevel);

    default List<Feat> findProgressionFeats(UUID archetypeId, int unlockLevel) {
        return findArchetypeFeats(archetypeId, unlockLevel);
    }

    default List<Feat> findSubclassProgressionFeats(UUID subclassId, int unlockLevel) {
        return findSubclassFeats(subclassId, unlockLevel);
    }

    List<Feat> findAllFeatsForArchetype(UUID archetypeId);

    default List<SpellJpaEntity> findSpellsWithCursor(Ruleset ruleset, Integer level, String school, String q, String afterName, UUID afterId, int limit) {
        return findSpellsWithCursor(ruleset, level != null ? List.of(level) : null, school != null ? List.of(school) : null, q, afterName, afterId, limit, null);
    }

    List<SpellJpaEntity> findSpellsWithCursor(Ruleset ruleset, List<Integer> levels, List<String> schools, String q, String afterName, UUID afterId, int limit, UUID ownerId);

    default List<FeatJpaEntity> findFeatsWithCursor(Ruleset ruleset, String q, String afterName, UUID afterId, int limit) {
        return findFeatsWithCursor(ruleset, q, afterName, afterId, limit, null);
    }

    default List<FeatJpaEntity> findFeatsWithCursor(Ruleset ruleset, String q, String afterName, UUID afterId, int limit, UUID ownerId) {
        return findFeatsWithCursor(ruleset, null, q, afterName, afterId, limit, ownerId);
    }

    List<FeatJpaEntity> findFeatsWithCursor(Ruleset ruleset, List<String> featTypes, String q, String afterName, UUID afterId, int limit, UUID ownerId);

    default List<Item> findItemsWithCursor(Ruleset ruleset, String category, String rarity, String q, String afterName, UUID afterId, int limit) {
        return findItemsWithCursor(ruleset, category != null ? List.of(category) : null, rarity != null ? List.of(rarity) : null, q, afterName, afterId, limit, null);
    }

    List<Item> findItemsWithCursor(Ruleset ruleset, List<String> categories, List<String> rarities, String q, String afterName, UUID afterId, int limit, UUID ownerId);

    default List<Archetype> findArchetypesWithCursor(Ruleset ruleset, String q, String afterName, UUID afterId, int limit) {
        return findArchetypesWithCursor(ruleset, q, afterName, afterId, limit, null);
    }

    List<Archetype> findArchetypesWithCursor(Ruleset ruleset, String q, String afterName, UUID afterId, int limit, UUID ownerId);

    default List<Lineage> findLineagesWithCursor(Ruleset ruleset, String q, String afterName, UUID afterId, int limit) {
        return findLineagesWithCursor(ruleset, q, afterName, afterId, limit, null);
    }

    List<Lineage> findLineagesWithCursor(Ruleset ruleset, String q, String afterName, UUID afterId, int limit, UUID ownerId);

    Spell saveSpell(Spell spell);

    Feat saveFeat(Feat feat);

    Item saveItem(Item item);

    Archetype saveArchetype(Archetype archetype);

    Lineage saveLineage(Lineage lineage);

    Subclass saveSubclass(Subclass subclass);

    default void saveArchetypeFeatLink(UUID archetypeId, UUID featId, int unlockLevel) {
    }

    default void saveSubclassFeatLink(UUID subclassId, UUID featId, int unlockLevel) {
    }

    default void saveLineageFeatLink(UUID lineageId, UUID featId, int unlockLevel) {
    }

    default List<Feat> findLineageFeats(UUID lineageId, int unlockLevel) {
        return List.of();
    }

    default List<Feat> findAllFeatsForLineage(UUID lineageId) {
        return List.of();
    }

    default Map<UUID, StatusEffectDto> findStatusEffectsByIds(List<UUID> ids) {
        return Map.of();
    }

    default Map<UUID, List<SpellStatusEffectDto>> findSpellStatusEffectsBySpellIds(List<UUID> spellIds) {
        return Map.of();
    }

    default List<SpellStatusEffectDto> replaceSpellStatusEffects(UUID spellId, List<SpellStatusEffectRequest> requests) {
        return List.of();
    }

    default Optional<StatusEffect> findStatusEffectById(UUID id) {
        return Optional.empty();
    }

    default StatusEffect saveStatusEffect(StatusEffect statusEffect) {
        throw new UnsupportedOperationException("saveStatusEffect not implemented");
    }

    default List<Spell> findTavernSpells(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        return List.of();
    }

    default List<Feat> findTavernFeats(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        return List.of();
    }

    default List<Item> findTavernItems(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        return List.of();
    }

    default List<Archetype> findTavernArchetypes(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        return List.of();
    }

    default List<Subclass> findTavernSubclasses(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        return List.of();
    }

    default List<Lineage> findTavernLineages(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        return List.of();
    }

    default List<StatusEffect> findTavernStatusEffects(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        return List.of();
    }
}
