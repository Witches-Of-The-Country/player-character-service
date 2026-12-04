package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.playerCharacter.application.dto.SpellStatusEffectDto;
import com.dungeoneer.playerCharacter.application.dto.SpellStatusEffectRequest;
import com.dungeoneer.playerCharacter.application.dto.StatusEffectDto;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ReferenceDataPersistenceAdapter implements ReferenceDataRepository {

    private final SpringDataArchetypeRepository archetypeRepository;
    private final SpringDataLineageRepository lineageRepository;
    private final SpringDataBackgroundRepository backgroundRepository;
    private final SpringDataSpellRepository spellRepository;
    private final SpringDataFeatRepository featRepository;
    private final SpringDataItemRepository itemRepository;
    private final SpringDataSubclassRepository subclassRepository;
    private final SpringDataArchetypeFeatRepository archetypeFeatRepository;
    private final SpringDataSubclassFeatRepository subclassFeatRepository;
    private final SpringDataLineageFeatRepository lineageFeatRepository;
    private final SpringDataSpellStatusEffectRepository spellStatusEffectRepository;
    private final SpringDataStatusEffectRepository statusEffectRepository;

    public ReferenceDataPersistenceAdapter(
            SpringDataArchetypeRepository archetypeRepository,
            SpringDataLineageRepository lineageRepository,
            SpringDataBackgroundRepository backgroundRepository,
            SpringDataSpellRepository spellRepository,
            SpringDataFeatRepository featRepository,
            SpringDataItemRepository itemRepository,
            SpringDataSubclassRepository subclassRepository,
            SpringDataArchetypeFeatRepository archetypeFeatRepository,
            SpringDataSubclassFeatRepository subclassFeatRepository,
            SpringDataLineageFeatRepository lineageFeatRepository,
            SpringDataSpellStatusEffectRepository spellStatusEffectRepository,
            SpringDataStatusEffectRepository statusEffectRepository
    ) {
        this.archetypeRepository = archetypeRepository;
        this.lineageRepository = lineageRepository;
        this.backgroundRepository = backgroundRepository;
        this.spellRepository = spellRepository;
        this.featRepository = featRepository;
        this.itemRepository = itemRepository;
        this.subclassRepository = subclassRepository;
        this.archetypeFeatRepository = archetypeFeatRepository;
        this.subclassFeatRepository = subclassFeatRepository;
        this.lineageFeatRepository = lineageFeatRepository;
        this.spellStatusEffectRepository = spellStatusEffectRepository;
        this.statusEffectRepository = statusEffectRepository;
    }

    @Override
    public List<Archetype> findArchetypesByRuleset(Ruleset ruleset) {
        List<ArchetypeJpaEntity> entities = (ruleset == null)
                ? archetypeRepository.findAll()
                : archetypeRepository.findByRuleset(ruleset);
        return entities.stream().map(ArchetypeJpaEntity::toDomain).toList();
    }

    @Override
    public List<Lineage> findLineagesByRuleset(Ruleset ruleset) {
        List<LineageJpaEntity> entities = (ruleset == null)
                ? lineageRepository.findAll()
                : lineageRepository.findByRuleset(ruleset);
        return entities.stream().map(LineageJpaEntity::toDomain).toList();
    }

    @Override
    public List<Background> findBackgroundsByRuleset(Ruleset ruleset) {
        List<BackgroundJpaEntity> entities = (ruleset == null)
                ? backgroundRepository.findAllSrd()
                : backgroundRepository.findByRuleset(ruleset);
        return entities.stream().map(BackgroundJpaEntity::toDomain).toList();
    }

    @Override
    @Cacheable(value = "ref-srd-by-id", key = "'arch:' + #id", unless = "#result == null || #result.isEmpty() || #result.get().ruleset == T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Optional<Archetype> findArchetypeById(UUID id) {
        return archetypeRepository.findById(id).map(ArchetypeJpaEntity::toDomain);
    }

    @Override
    @Cacheable(value = "ref-srd-by-id", key = "'lin:' + #id", unless = "#result == null || #result.isEmpty() || #result.get().ruleset == T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Optional<Lineage> findLineageById(UUID id) {
        return lineageRepository.findById(id).map(LineageJpaEntity::toDomain);
    }

    @Override
    @Cacheable(value = "ref-srd-by-id", key = "'bg:' + #id", unless = "#result == null || #result.isEmpty() || #result.get().ruleset == T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Optional<Background> findBackgroundById(UUID id) {
        return backgroundRepository.findById(id).map(BackgroundJpaEntity::toDomain);
    }

    @Override
    public Optional<Spell> findSpellById(UUID id) {
        return spellRepository.findById(id).map(SpellJpaEntity::toDomain);
    }

    @Override
    public Optional<Item> findItemById(UUID id) {
        return itemRepository.findById(id).map(ItemJpaEntity::toDomain);
    }

    @Override
    public Optional<Feat> findFeatById(UUID id) {
        return featRepository.findById(id).map(FeatJpaEntity::toDomain);
    }

    @Override
    @Cacheable(value = "ref-srd-by-id", key = "'sub:' + #id", unless = "#result == null || #result.isEmpty() || #result.get().ruleset == T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Optional<Subclass> findSubclassById(UUID id) {
        return subclassRepository.findById(id).map(SubclassJpaEntity::toDomain);
    }

    @Override
    public Map<UUID, Item> findItemsByIds(Collection<UUID> ids) {
        return findByIdsBatch(ids, itemRepository::findAllById, ItemJpaEntity::toDomain, Item::getId);
    }

    @Override
    public Map<UUID, Feat> findFeatsByIds(Collection<UUID> ids) {
        return findByIdsBatch(ids, featRepository::findAllById, FeatJpaEntity::toDomain, Feat::getId);
    }

    @Override
    public Map<UUID, Archetype> findArchetypesByIds(Collection<UUID> ids) {
        return findByIdsBatch(ids, archetypeRepository::findAllById, ArchetypeJpaEntity::toDomain, Archetype::getId);
    }

    @Override
    public Map<UUID, Subclass> findSubclassesByIds(Collection<UUID> ids) {
        return findByIdsBatch(ids, subclassRepository::findAllById, SubclassJpaEntity::toDomain, Subclass::getId);
    }

    @Override
    public Map<UUID, Lineage> findLineagesByIds(Collection<UUID> ids) {
        return findByIdsBatch(ids, lineageRepository::findAllById, LineageJpaEntity::toDomain, Lineage::getId);
    }

    @Override
    public Map<UUID, Background> findBackgroundsByIds(Collection<UUID> ids) {
        return findByIdsBatch(ids, backgroundRepository::findAllById, BackgroundJpaEntity::toDomain, Background::getId);
    }

    private <E, D> Map<UUID, D> findByIdsBatch(
            Collection<UUID> ids,
            Function<Collection<UUID>, List<E>> finder,
            Function<E, D> mapper,
            Function<D, UUID> idExtractor
    ) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        List<UUID> distinctIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        return finder.apply(distinctIds).stream()
                .map(mapper)
                .collect(Collectors.toMap(idExtractor, Function.identity(), (a, b) -> a));
    }

    @Override
    public List<Subclass> findSubclassesByArchetypeId(UUID archetypeId, Ruleset ruleset, UUID ownerId) {
        return subclassRepository.findAccessibleSubclasses(archetypeId, ruleset, ownerId).stream()
                .map(SubclassJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<Feat> findArchetypeFeats(UUID archetypeId, int unlockLevel) {
        List<ArchetypeFeatJpaEntity> links = archetypeFeatRepository.findByArchetypeIdAndUnlockLevel(archetypeId, unlockLevel);
        return resolveLinkedFeats(links.stream().map(ArchetypeFeatJpaEntity::getFeatId).toList());
    }

    @Override
    public List<Feat> findSubclassFeats(UUID subclassId, int unlockLevel) {
        List<SubclassFeatJpaEntity> links = subclassFeatRepository.findBySubclassIdAndUnlockLevel(subclassId, unlockLevel);
        return resolveLinkedFeats(links.stream().map(SubclassFeatJpaEntity::getFeatId).toList());
    }

    @Override
    public List<Feat> findAllFeatsForArchetype(UUID archetypeId) {
        List<ArchetypeFeatJpaEntity> links = archetypeFeatRepository.findByArchetypeIdOrderByUnlockLevelAsc(archetypeId);
        return resolveLinkedFeats(links.stream().map(ArchetypeFeatJpaEntity::getFeatId).toList());
    }

    private List<Feat> resolveLinkedFeats(List<UUID> featIds) {
        if (featIds == null || featIds.isEmpty()) {
            return List.of();
        }
        Map<UUID, Feat> byId = featRepository.findAllById(featIds).stream()
                .map(FeatJpaEntity::toDomain)
                .collect(Collectors.toMap(Feat::getId, Function.identity(), (a, b) -> a));
        List<Feat> result = new ArrayList<>(featIds.size());
        for (UUID featId : featIds) {
            Feat feat = byId.get(featId);
            if (feat != null) {
                result.add(feat);
            }
        }
        return result;
    }

    @Override
    public List<SpellJpaEntity> findSpellsWithCursor(Ruleset ruleset, List<Integer> levels, List<String> schools, String q, String afterName, UUID afterId, int limit, UUID ownerId) {
        String rulesetStr = ruleset != null ? ruleset.name() : null;
        String levelsStr = (levels != null && !levels.isEmpty()) ? levels.stream().map(String::valueOf).collect(Collectors.joining(",")) : null;
        String schoolsStr = (schools != null && !schools.isEmpty()) ? String.join(",", schools) : null;
        return spellRepository.findSpellsWithCursor(rulesetStr, levelsStr, schoolsStr, q, afterName, afterId, limit, ownerId);
    }

    @Override
    public List<FeatJpaEntity> findFeatsWithCursor(Ruleset ruleset, List<String> featTypes, String q, String afterName, UUID afterId, int limit, UUID ownerId) {
        String rulesetStr = ruleset != null ? ruleset.name() : null;
        String featTypesStr = (featTypes != null && !featTypes.isEmpty()) ? String.join(",", featTypes) : null;
        return featRepository.findFeatsWithCursor(rulesetStr, featTypesStr, q, afterName, afterId, limit, ownerId);
    }

    @Override
    public List<Item> findItemsWithCursor(Ruleset ruleset, List<String> categories, List<String> rarities, String q, String afterName, UUID afterId, int limit, UUID ownerId) {
        String rulesetStr = ruleset != null ? ruleset.name() : null;
        String categoriesStr = (categories != null && !categories.isEmpty()) ? String.join(",", categories) : null;
        String raritiesStr = (rarities != null && !rarities.isEmpty()) ? String.join(",", rarities) : null;
        return itemRepository.findItemsWithCursor(rulesetStr, categoriesStr, raritiesStr, q, afterName, afterId, limit, ownerId)
                .stream().map(ItemJpaEntity::toDomain).toList();
    }

    @Override
    public List<Archetype> findArchetypesWithCursor(Ruleset ruleset, String q, String afterName, UUID afterId, int limit, UUID ownerId) {
        String rulesetStr = ruleset != null ? ruleset.name() : null;
        return archetypeRepository.findArchetypesWithCursor(rulesetStr, q, afterName, afterId, limit, ownerId)
                .stream().map(ArchetypeJpaEntity::toDomain).toList();
    }

    @Override
    public List<Lineage> findLineagesWithCursor(Ruleset ruleset, String q, String afterName, UUID afterId, int limit, UUID ownerId) {
        String rulesetStr = ruleset != null ? ruleset.name() : null;
        return lineageRepository.findLineagesWithCursor(rulesetStr, q, afterName, afterId, limit, ownerId)
                .stream().map(LineageJpaEntity::toDomain).toList();
    }

    @Override
    @CacheEvict(value = "ref-spells-cursor", allEntries = true, condition = "#spell.ruleset != T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Spell saveSpell(Spell spell) {
        SpellJpaEntity entity = new SpellJpaEntity();
        entity.setId(spell.getId());
        entity.setRuleset(spell.getRuleset());
        entity.setSlug(spell.getSlug());
        entity.setNameEn(spell.getNameEn());
        entity.setName(spell.getName());
        entity.setLevel(spell.getLevel());
        entity.setSchool(spell.getSchool());
        entity.setCastingTime(spell.getCastingTime());
        entity.setRangeArea(spell.getRangeArea());
        entity.setComponents(spell.getComponents());
        entity.setDuration(spell.getDuration());
        entity.setDescription(spell.getDescription());
        entity.setSource(spell.getSource());
        entity.setOwnerId(spell.getOwnerId());
        entity.setTavernId(spell.getTavernId());
        entity.setModerationStatus(spell.getModerationStatus());
        entity.setModuleTag(spell.getModuleTag());
        entity.setDeletedAt(spell.getDeletedAt());
        entity.setMechanicalProperties(SpellJpaEntity.serializeMechanics(spell.getMechanics()));

        SpellJpaEntity saved = spellRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    public Map<UUID, StatusEffectDto> findStatusEffectsByIds(List<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return statusEffectRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(
                        StatusEffectJpaEntity::getId,
                        e -> new StatusEffectDto(
                                e.getId(), e.getRuleset(), e.getSlug(), e.getNameEn(), e.getName(), e.getDescription(),
                                e.isSkipsTurn(), e.isBlocksActions(), e.isBlocksReactions(), e.isBlocksMovement(),
                                e.isBreaksConcentration(), e.getModifiers(), e.getSource(), e.getOwnerId()
                        )
                ));
    }

    @Override
    public Map<UUID, List<SpellStatusEffectDto>> findSpellStatusEffectsBySpellIds(List<UUID> spellIds) {
        if (spellIds == null || spellIds.isEmpty()) {
            return Map.of();
        }
        List<SpellStatusEffectJpaEntity> links = spellStatusEffectRepository.findBySpellIdIn(spellIds);
        if (links.isEmpty()) {
            return Map.of();
        }
        List<UUID> statusEffectIds = links.stream()
                .map(SpellStatusEffectJpaEntity::getStatusEffectId)
                .distinct()
                .toList();
        Map<UUID, StatusEffectJpaEntity> effectsById = statusEffectRepository.findAllById(statusEffectIds).stream()
                .collect(Collectors.toMap(StatusEffectJpaEntity::getId, Function.identity()));

        Map<UUID, List<SpellStatusEffectDto>> result = new HashMap<>();
        for (SpellStatusEffectJpaEntity link : links) {
            StatusEffectJpaEntity se = effectsById.get(link.getStatusEffectId());
            if (se == null) {
                continue;
            }
            SpellStatusEffectDto dto = new SpellStatusEffectDto(
                    link.getId(),
                    se.getId(),
                    se.getSlug(),
                    se.getName(),
                    se.getNameEn(),
                    se.getDescription(),
                    link.getTriggerType(),
                    link.getSaveAbility(),
                    link.getDurationRounds(),
                    link.isRepeatSaveEndOfTurn(),
                    link.getTargetType() != null ? link.getTargetType() : "TARGET"
            );
            result.computeIfAbsent(link.getSpellId(), k -> new ArrayList<>()).add(dto);
        }
        return result;
    }

    @Override
    public List<SpellStatusEffectDto> replaceSpellStatusEffects(UUID spellId, List<SpellStatusEffectRequest> requests) {
        spellStatusEffectRepository.deleteBySpellId(spellId);
        spellStatusEffectRepository.flush();
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }
        List<SpellStatusEffectJpaEntity> toSave = new ArrayList<>();
        for (SpellStatusEffectRequest req : requests) {
            SpellStatusEffectJpaEntity entity = new SpellStatusEffectJpaEntity();
            entity.setSpellId(spellId);
            entity.setStatusEffectId(req.statusEffectId());
            entity.setTriggerType(req.resolvedTriggerType());
            entity.setSaveAbility(req.resolvedSaveAbility());
            entity.setDurationRounds(req.durationRounds());
            entity.setRepeatSaveEndOfTurn(req.resolvedRepeatSaveEndOfTurn());
            entity.setTargetType(req.resolvedTargetType());
            toSave.add(entity);
        }
        spellStatusEffectRepository.saveAll(toSave);
        return findSpellStatusEffectsBySpellIds(List.of(spellId)).getOrDefault(spellId, List.of());
    }

    @Override
    @CacheEvict(value = "ref-feats-cursor", allEntries = true, condition = "#feat.ruleset != T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Feat saveFeat(Feat feat) {
        FeatJpaEntity entity = FeatJpaEntity.fromDomain(feat);
        FeatJpaEntity saved = featRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    @CacheEvict(value = "ref-items-cursor", allEntries = true, condition = "#item.ruleset != T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Item saveItem(Item item) {
        ItemJpaEntity entity = ItemJpaEntity.fromDomain(item);
        ItemJpaEntity saved = itemRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    @CacheEvict(value = {"ref-archetypes-by-ruleset", "ref-archetypes-cursor", "ref-srd-by-id"}, allEntries = true, condition = "#archetype.ruleset != T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Archetype saveArchetype(Archetype archetype) {
        ArchetypeJpaEntity entity = ArchetypeJpaEntity.fromDomain(archetype);
        ArchetypeJpaEntity saved = archetypeRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    @CacheEvict(value = {"ref-lineages-by-ruleset", "ref-lineages-cursor", "ref-srd-by-id"}, allEntries = true, condition = "#lineage.ruleset != T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Lineage saveLineage(Lineage lineage) {
        LineageJpaEntity entity = LineageJpaEntity.fromDomain(lineage);
        LineageJpaEntity saved = lineageRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    @CacheEvict(value = {"ref-backgrounds-by-ruleset", "ref-srd-by-id"}, allEntries = true, condition = "#background.ruleset != T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Background saveBackground(Background background) {
        BackgroundJpaEntity entity = BackgroundJpaEntity.fromDomain(background);
        BackgroundJpaEntity saved = backgroundRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    @CacheEvict(value = {"ref-subclasses-by-archetype", "ref-srd-by-id"}, allEntries = true, condition = "#subclass.ruleset != T(com.dungeoneer.playerCharacter.domain.model.Ruleset).HOMEBREW")
    public Subclass saveSubclass(Subclass subclass) {
        SubclassJpaEntity entity = SubclassJpaEntity.fromDomain(subclass);
        SubclassJpaEntity saved = subclassRepository.save(entity);
        return saved.toDomain();
    }

    @Override
    public void saveArchetypeFeatLink(UUID archetypeId, UUID featId, int unlockLevel) {
        ArchetypeFeatJpaEntity link = new ArchetypeFeatJpaEntity(UUID.randomUUID(), archetypeId, featId, unlockLevel);
        archetypeFeatRepository.save(link);
    }

    @Override
    public void saveSubclassFeatLink(UUID subclassId, UUID featId, int unlockLevel) {
        SubclassFeatJpaEntity link = new SubclassFeatJpaEntity(UUID.randomUUID(), subclassId, featId, unlockLevel);
        subclassFeatRepository.save(link);
    }

    @Override
    public void saveLineageFeatLink(UUID lineageId, UUID featId, int unlockLevel) {
        LineageFeatJpaEntity link = new LineageFeatJpaEntity(lineageId, featId, unlockLevel);
        lineageFeatRepository.save(link);
    }

    @Override
    public List<Feat> findLineageFeats(UUID lineageId, int unlockLevel) {
        List<LineageFeatJpaEntity> links = lineageFeatRepository.findByLineageIdAndUnlockLevel(lineageId, unlockLevel);
        return resolveLinkedFeats(links.stream().map(LineageFeatJpaEntity::getFeatId).toList());
    }

    @Override
    public List<Feat> findAllFeatsForLineage(UUID lineageId) {
        List<LineageFeatJpaEntity> links = lineageFeatRepository.findByLineageId(lineageId);
        return resolveLinkedFeats(links.stream().map(LineageFeatJpaEntity::getFeatId).toList());
    }

    @Override
    public Optional<StatusEffect> findStatusEffectById(UUID id) {
        return statusEffectRepository.findById(id).map(this::toStatusEffectDomain);
    }

    @Override
    public StatusEffect saveStatusEffect(StatusEffect se) {
        StatusEffectJpaEntity entity = new StatusEffectJpaEntity();
        entity.setId(se.id());
        entity.setRuleset(se.ruleset());
        entity.setSlug(se.slug());
        entity.setNameEn(se.nameEn());
        entity.setName(se.name());
        entity.setDescription(se.description());
        entity.setSkipsTurn(se.skipsTurn());
        entity.setBlocksActions(se.blocksActions());
        entity.setBlocksReactions(se.blocksReactions());
        entity.setBlocksMovement(se.blocksMovement());
        entity.setBreaksConcentration(se.breaksConcentration());
        entity.setModifiers(se.modifiers());
        entity.setSource(se.source());
        entity.setOwnerId(se.ownerId());
        entity.setTavernId(se.tavernId());
        entity.setModerationStatus(se.moderationStatus());
        entity.setModuleTag(se.moduleTag());
        entity.setDeletedAt(se.deletedAt());
        return toStatusEffectDomain(statusEffectRepository.save(entity));
    }

    @Override
    public List<Spell> findTavernSpells(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        if (tavernIds == null || tavernIds.isEmpty()) return List.of();
        return spellRepository.findTavernSpells(tavernIds, status, normalizeBlank(moduleTag), normalizeBlank(q), PageRequest.of(0, limit))
                .stream().map(SpellJpaEntity::toDomain).toList();
    }

    @Override
    public List<Feat> findTavernFeats(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        if (tavernIds == null || tavernIds.isEmpty()) return List.of();
        return featRepository.findTavernFeats(tavernIds, status, normalizeBlank(moduleTag), normalizeBlank(q), PageRequest.of(0, limit))
                .stream().map(FeatJpaEntity::toDomain).toList();
    }

    @Override
    public List<Item> findTavernItems(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        if (tavernIds == null || tavernIds.isEmpty()) return List.of();
        return itemRepository.findTavernItems(tavernIds, status, normalizeBlank(moduleTag), normalizeBlank(q), PageRequest.of(0, limit))
                .stream().map(ItemJpaEntity::toDomain).toList();
    }

    @Override
    public List<Archetype> findTavernArchetypes(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        if (tavernIds == null || tavernIds.isEmpty()) return List.of();
        return archetypeRepository.findTavernArchetypes(tavernIds, status, normalizeBlank(moduleTag), normalizeBlank(q), PageRequest.of(0, limit))
                .stream().map(ArchetypeJpaEntity::toDomain).toList();
    }

    @Override
    public List<Subclass> findTavernSubclasses(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        if (tavernIds == null || tavernIds.isEmpty()) return List.of();
        return subclassRepository.findTavernSubclasses(tavernIds, status, normalizeBlank(moduleTag), normalizeBlank(q), PageRequest.of(0, limit))
                .stream().map(SubclassJpaEntity::toDomain).toList();
    }

    @Override
    public List<Lineage> findTavernLineages(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        if (tavernIds == null || tavernIds.isEmpty()) return List.of();
        return lineageRepository.findTavernLineages(tavernIds, status, normalizeBlank(moduleTag), normalizeBlank(q), PageRequest.of(0, limit))
                .stream().map(LineageJpaEntity::toDomain).toList();
    }

    @Override
    public List<Background> findTavernBackgrounds(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        if (tavernIds == null || tavernIds.isEmpty()) return List.of();
        return backgroundRepository.findTavernBackgrounds(tavernIds, status, normalizeBlank(moduleTag), normalizeBlank(q), PageRequest.of(0, limit))
                .stream().map(BackgroundJpaEntity::toDomain).toList();
    }

    @Override
    public List<StatusEffect> findTavernStatusEffects(List<UUID> tavernIds, ModerationStatus status, String moduleTag, String q, int limit) {
        if (tavernIds == null || tavernIds.isEmpty()) return List.of();
        return statusEffectRepository.findTavernStatusEffects(tavernIds, status, normalizeBlank(moduleTag), normalizeBlank(q), PageRequest.of(0, limit))
                .stream().map(this::toStatusEffectDomain).toList();
    }

    private StatusEffect toStatusEffectDomain(StatusEffectJpaEntity e) {
        return new StatusEffect(
                e.getId(), e.getRuleset(), e.getSlug(), e.getNameEn(), e.getName(), e.getDescription(),
                e.isSkipsTurn(), e.isBlocksActions(), e.isBlocksReactions(), e.isBlocksMovement(),
                e.isBreaksConcentration(), e.getModifiers(), e.getSource(), e.getOwnerId(),
                e.getTavernId(), e.getModerationStatus(), e.getModuleTag(), e.getDeletedAt()
        );
    }

    private static String normalizeBlank(String s) {
        return (s == null || s.isBlank()) ? "" : s.trim();
    }
}
