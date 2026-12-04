package com.dungeoneer.tavern.application.service;

import com.dungeoneer.playerCharacter.application.dto.ArchetypeDto;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewArchetypeRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewFeatRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewItemRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewLineageRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewSpellRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewStatusEffectRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewSubclassRequest;
import com.dungeoneer.playerCharacter.application.dto.FeatDto;
import com.dungeoneer.playerCharacter.application.dto.ItemDto;
import com.dungeoneer.playerCharacter.application.dto.LineageDto;
import com.dungeoneer.playerCharacter.application.dto.SpellDto;
import com.dungeoneer.playerCharacter.application.dto.StatusEffectDto;
import com.dungeoneer.playerCharacter.application.dto.SubclassDto;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;
import com.dungeoneer.playerCharacter.domain.model.Archetype;
import com.dungeoneer.playerCharacter.domain.model.EmptyItemMechanics;
import com.dungeoneer.playerCharacter.domain.model.Feat;
import com.dungeoneer.playerCharacter.domain.model.FeatType;
import com.dungeoneer.playerCharacter.domain.model.HitDiceEnum;
import com.dungeoneer.playerCharacter.domain.model.Item;
import com.dungeoneer.playerCharacter.domain.model.ItemMechanics;
import com.dungeoneer.playerCharacter.domain.model.Lineage;
import com.dungeoneer.playerCharacter.domain.model.MechanicalEffects;
import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.playerCharacter.domain.model.Spell;
import com.dungeoneer.playerCharacter.domain.model.SpellMechanics;
import com.dungeoneer.playerCharacter.domain.model.SpellPreparationType;
import com.dungeoneer.playerCharacter.domain.model.SpellcastingType;
import com.dungeoneer.playerCharacter.domain.model.StatusEffect;
import com.dungeoneer.playerCharacter.domain.model.Subclass;
import com.dungeoneer.tavern.application.dto.TavernHomebrewEntryResponse;
import com.dungeoneer.tavern.application.dto.TavernPendingQueueResponse;
import com.dungeoneer.tavern.application.port.in.TavernHomebrewUseCase;
import com.dungeoneer.tavern.domain.exception.TavernNotFoundException;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import com.dungeoneer.tavern.domain.model.TavernMember;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@Transactional
public class TavernHomebrewService implements TavernHomebrewUseCase {

    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");

    private final ReferenceDataRepository repository;
    private final TavernHomebrewAuthorizationHelper auth;

    public TavernHomebrewService(
            ReferenceDataRepository repository,
            TavernHomebrewAuthorizationHelper auth) {
        this.repository = repository;
        this.auth = auth;
    }

    @Override
    public TavernHomebrewEntryResponse createSpell(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewSpellRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        ModerationStatus status = auth.resolveStatusOnCreate(actor);
        UUID id = UUID.randomUUID();
        String slug = toSlug(request.name()) + "-" + id.toString().substring(0, 6);
        String nameEn = nonBlankOrDefault(request.nameEn(), slug);
        SpellMechanics mechanics = request.mechanicalProperties() != null ? request.mechanicalProperties().toDomain() : SpellMechanics.empty();

        Spell spell = new Spell(
                id, Ruleset.HOMEBREW, slug, nameEn, request.name(), request.level(), request.school(),
                request.castingTime(), request.rangeArea(), request.components(), request.duration(),
                request.description(), "HOMEBREW", actorUserId, mechanics,
                tavernId, status, normalizeTag(moduleTag), null
        );
        Spell saved = repository.saveSpell(spell);
        return toResponse(saved);
    }

    @Override
    public TavernHomebrewEntryResponse updateSpell(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewSpellRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        Spell existing = requireActiveSpell(tavernId, id);
        auth.verifyWritePermission(actor, existing.getOwnerId());
        ModerationStatus status = auth.resolveStatusOnUpdate(actor);
        SpellMechanics mechanics = request.mechanicalProperties() != null ? request.mechanicalProperties().toDomain() : SpellMechanics.empty();

        Spell updated = new Spell(
                existing.getId(), Ruleset.HOMEBREW, existing.getSlug(),
                nonBlankOrDefault(request.nameEn(), existing.getNameEn()),
                request.name(), request.level(), request.school(),
                request.castingTime(), request.rangeArea(), request.components(), request.duration(),
                request.description(), "HOMEBREW", existing.getOwnerId(), mechanics,
                tavernId, status, moduleTag != null ? normalizeTag(moduleTag) : existing.getModuleTag(), null
        );
        return toResponse(repository.saveSpell(updated));
    }

    @Override
    public TavernHomebrewEntryResponse createFeat(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewFeatRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        ModerationStatus status = auth.resolveStatusOnCreate(actor);
        UUID id = UUID.randomUUID();
        String slug = toSlug(request.name()) + "-" + id.toString().substring(0, 6);

        Feat feat = new Feat(
                id, Ruleset.HOMEBREW, slug, nonBlankOrDefault(request.nameEn(), slug),
                request.name(), request.prerequisites(), request.description(),
                "HOMEBREW", actorUserId,
                request.featType() != null ? request.featType() : FeatType.GENERAL,
                request.mechanicalEffects() != null ? request.mechanicalEffects() : MechanicalEffects.empty(),
                tavernId, status, normalizeTag(moduleTag), null
        );
        return toResponse(repository.saveFeat(feat));
    }

    @Override
    public TavernHomebrewEntryResponse updateFeat(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewFeatRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        Feat existing = requireActiveFeat(tavernId, id);
        auth.verifyWritePermission(actor, existing.getOwnerId());
        ModerationStatus status = auth.resolveStatusOnUpdate(actor);

        Feat updated = new Feat(
                existing.getId(), Ruleset.HOMEBREW, existing.getSlug(),
                nonBlankOrDefault(request.nameEn(), existing.getNameEn()),
                request.name(), request.prerequisites(), request.description(),
                "HOMEBREW", existing.getOwnerId(),
                request.featType() != null ? request.featType() : existing.getFeatType(),
                request.mechanicalEffects() != null ? request.mechanicalEffects() : existing.getMechanicalEffects(),
                tavernId, status, moduleTag != null ? normalizeTag(moduleTag) : existing.getModuleTag(), null
        );
        return toResponse(repository.saveFeat(updated));
    }

    @Override
    public TavernHomebrewEntryResponse createItem(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewItemRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        ModerationStatus status = auth.resolveStatusOnCreate(actor);
        UUID id = UUID.randomUUID();
        String slug = toSlug(request.name()) + "-" + id.toString().substring(0, 6);
        ItemMechanics mechanics = request.mechanicalProperties() != null ? request.mechanicalProperties().toDomain(request.itemCategory()) : new EmptyItemMechanics();

        Item item = new Item(
                id, Ruleset.HOMEBREW, slug, nonBlankOrDefault(request.nameEn(), slug),
                request.name(), request.itemCategory(), request.itemType(), request.rarity(),
                Boolean.TRUE.equals(request.attunement()), request.cost(), request.weight(),
                request.description(), "HOMEBREW", actorUserId, mechanics, request.defaultSlot(),
                tavernId, status, normalizeTag(moduleTag), null
        );
        return toResponse(repository.saveItem(item));
    }

    @Override
    public TavernHomebrewEntryResponse updateItem(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewItemRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        Item existing = requireActiveItem(tavernId, id);
        auth.verifyWritePermission(actor, existing.getOwnerId());
        ModerationStatus status = auth.resolveStatusOnUpdate(actor);
        ItemMechanics mechanics = request.mechanicalProperties() != null ? request.mechanicalProperties().toDomain(request.itemCategory()) : existing.getMechanicalProperties();

        Item updated = new Item(
                existing.getId(), Ruleset.HOMEBREW, existing.getSlug(),
                nonBlankOrDefault(request.nameEn(), existing.getNameEn()),
                request.name(), request.itemCategory(), request.itemType(), request.rarity(),
                Boolean.TRUE.equals(request.attunement()), request.cost(), request.weight(),
                request.description(), "HOMEBREW", existing.getOwnerId(), mechanics, request.defaultSlot(),
                tavernId, status, moduleTag != null ? normalizeTag(moduleTag) : existing.getModuleTag(), null
        );
        return toResponse(repository.saveItem(updated));
    }

    @Override
    public TavernHomebrewEntryResponse createArchetype(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewArchetypeRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        ModerationStatus status = auth.resolveStatusOnCreate(actor);
        UUID id = UUID.randomUUID();

        Archetype archetype = new Archetype(
                id, request.name(), HitDiceEnum.fromString(request.hitDice()), request.primaryAbility(),
                request.savingThrowProficiencies(), request.armorProficiencies(), request.weaponProficiencies(),
                SpellcastingType.valueOf(request.spellcastingType().trim().toUpperCase()),
                request.spellcastingAbility(), Ruleset.HOMEBREW, "HOMEBREW", actorUserId,
                request.subclassLevel() != null ? request.subclassLevel() : 3,
                request.spellPreparationType() != null && !request.spellPreparationType().isBlank()
                        ? SpellPreparationType.valueOf(request.spellPreparationType().trim().toUpperCase())
                        : SpellPreparationType.NONE,
                tavernId, status, normalizeTag(moduleTag), null
        );
        return toResponse(repository.saveArchetype(archetype));
    }

    @Override
    public TavernHomebrewEntryResponse updateArchetype(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewArchetypeRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        Archetype existing = requireActiveArchetype(tavernId, id);
        auth.verifyWritePermission(actor, existing.getOwnerId());
        ModerationStatus status = auth.resolveStatusOnUpdate(actor);

        Archetype updated = new Archetype(
                existing.getId(), request.name(), HitDiceEnum.fromString(request.hitDice()), request.primaryAbility(),
                request.savingThrowProficiencies(), request.armorProficiencies(), request.weaponProficiencies(),
                SpellcastingType.valueOf(request.spellcastingType().trim().toUpperCase()),
                request.spellcastingAbility(), Ruleset.HOMEBREW, "HOMEBREW", existing.getOwnerId(),
                request.subclassLevel() != null ? request.subclassLevel() : existing.getSubclassLevel(),
                request.spellPreparationType() != null && !request.spellPreparationType().isBlank()
                        ? SpellPreparationType.valueOf(request.spellPreparationType().trim().toUpperCase())
                        : existing.getSpellPreparationType(),
                tavernId, status, moduleTag != null ? normalizeTag(moduleTag) : existing.getModuleTag(), null
        );
        return toResponse(repository.saveArchetype(updated));
    }

    @Override
    public TavernHomebrewEntryResponse createSubclass(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewSubclassRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        ModerationStatus status = auth.resolveStatusOnCreate(actor);
        UUID id = UUID.randomUUID();
        String slug = toSlug(request.name()) + "-" + id.toString().substring(0, 6);

        Subclass subclass = new Subclass(
                id, request.archetypeId(), Ruleset.HOMEBREW, slug,
                nonBlankOrDefault(request.nameEn(), slug), request.name(), request.description(),
                "HOMEBREW", actorUserId, null, null, null,
                tavernId, status, normalizeTag(moduleTag), null
        );
        return toResponse(repository.saveSubclass(subclass));
    }

    @Override
    public TavernHomebrewEntryResponse updateSubclass(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewSubclassRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        Subclass existing = requireActiveSubclass(tavernId, id);
        auth.verifyWritePermission(actor, existing.getOwnerId());
        ModerationStatus status = auth.resolveStatusOnUpdate(actor);

        Subclass updated = new Subclass(
                existing.getId(), request.archetypeId(), Ruleset.HOMEBREW, existing.getSlug(),
                nonBlankOrDefault(request.nameEn(), existing.getNameEn()), request.name(), request.description(),
                "HOMEBREW", existing.getOwnerId(), existing.getSpellcastingType(),
                existing.getSpellcastingAbility(), existing.getSpellPreparationType(),
                tavernId, status, moduleTag != null ? normalizeTag(moduleTag) : existing.getModuleTag(), null
        );
        return toResponse(repository.saveSubclass(updated));
    }

    @Override
    public TavernHomebrewEntryResponse createLineage(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewLineageRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        ModerationStatus status = auth.resolveStatusOnCreate(actor);
        UUID id = UUID.randomUUID();

        Lineage lineage = new Lineage(
                id, request.name(), request.description(), request.speed(), request.size(),
                request.abilityBonuses(), request.traitsSummary(), Ruleset.HOMEBREW, "HOMEBREW", actorUserId,
                tavernId, status, normalizeTag(moduleTag), null
        );
        return toResponse(repository.saveLineage(lineage));
    }

    @Override
    public TavernHomebrewEntryResponse updateLineage(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewLineageRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        Lineage existing = requireActiveLineage(tavernId, id);
        auth.verifyWritePermission(actor, existing.getOwnerId());
        ModerationStatus status = auth.resolveStatusOnUpdate(actor);

        Lineage updated = new Lineage(
                existing.getId(), request.name(), request.description(), request.speed(), request.size(),
                request.abilityBonuses(), request.traitsSummary(), Ruleset.HOMEBREW, "HOMEBREW", existing.getOwnerId(),
                tavernId, status, moduleTag != null ? normalizeTag(moduleTag) : existing.getModuleTag(), null
        );
        return toResponse(repository.saveLineage(updated));
    }

    @Override
    public TavernHomebrewEntryResponse createStatusEffect(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewStatusEffectRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        ModerationStatus status = auth.resolveStatusOnCreate(actor);
        UUID id = UUID.randomUUID();
        String slug = toSlug(nonBlankOrDefault(request.nameEn(), request.name())) + "-" + id.toString().substring(0, 6);

        StatusEffect effect = new StatusEffect(
                id, "HOMEBREW", slug, nonBlankOrDefault(request.nameEn(), request.name()),
                request.name(), request.description(),
                request.skipsTurn(), request.blocksActions(), request.blocksReactions(),
                request.blocksMovement(), request.breaksConcentration(),
                request.modifiers() != null ? request.modifiers() : Map.of(),
                "HOMEBREW", actorUserId, tavernId, status, normalizeTag(moduleTag), null
        );
        return toResponse(repository.saveStatusEffect(effect));
    }

    @Override
    public TavernHomebrewEntryResponse updateStatusEffect(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewStatusEffectRequest request) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        StatusEffect existing = requireActiveStatusEffect(tavernId, id);
        auth.verifyWritePermission(actor, existing.ownerId());
        ModerationStatus status = auth.resolveStatusOnUpdate(actor);

        StatusEffect updated = new StatusEffect(
                existing.id(), "HOMEBREW", existing.slug(),
                nonBlankOrDefault(request.nameEn(), existing.nameEn()),
                request.name(), request.description(),
                request.skipsTurn(), request.blocksActions(), request.blocksReactions(),
                request.blocksMovement(), request.breaksConcentration(),
                request.modifiers() != null ? request.modifiers() : existing.modifiers(),
                "HOMEBREW", existing.ownerId(), tavernId, status,
                moduleTag != null ? normalizeTag(moduleTag) : existing.moduleTag(), null
        );
        return toResponse(repository.saveStatusEffect(updated));
    }

    @Override
    public void deleteEntry(UUID actorUserId, UUID tavernId, String category, UUID id) {
        TavernMember actor = auth.requireApprovedMember(tavernId, actorUserId);
        Instant now = Instant.now();
        switch (normalizeCategory(category)) {
            case "spells" -> {
                Spell s = requireActiveSpell(tavernId, id);
                auth.verifyWritePermission(actor, s.getOwnerId());
                repository.saveSpell(new Spell(s.getId(), s.getRuleset(), s.getSlug(), s.getNameEn(), s.getName(),
                        s.getLevel(), s.getSchool(), s.getCastingTime(), s.getRangeArea(), s.getComponents(),
                        s.getDuration(), s.getDescription(), s.getSource(), s.getOwnerId(), s.getMechanics(),
                        s.getTavernId(), s.getModerationStatus(), s.getModuleTag(), now));
            }
            case "feats" -> {
                Feat f = requireActiveFeat(tavernId, id);
                auth.verifyWritePermission(actor, f.getOwnerId());
                repository.saveFeat(new Feat(f.getId(), f.getRuleset(), f.getSlug(), f.getNameEn(), f.getName(),
                        f.getPrerequisites(), f.getDescription(), f.getSource(), f.getOwnerId(), f.getFeatType(),
                        f.getMechanicalEffects(), f.getTavernId(), f.getModerationStatus(), f.getModuleTag(), now));
            }
            case "items" -> {
                Item i = requireActiveItem(tavernId, id);
                auth.verifyWritePermission(actor, i.getOwnerId());
                repository.saveItem(new Item(i.getId(), i.getRuleset(), i.getSlug(), i.getNameEn(), i.getName(),
                        i.getItemCategory(), i.getItemType(), i.getRarity(), i.isAttunement(), i.getCost(),
                        i.getWeight(), i.getDescription(), i.getSource(), i.getOwnerId(), i.getMechanicalProperties(),
                        i.getDefaultSlot(), i.getTavernId(), i.getModerationStatus(), i.getModuleTag(), now));
            }
            case "archetypes" -> {
                Archetype a = requireActiveArchetype(tavernId, id);
                auth.verifyWritePermission(actor, a.getOwnerId());
                repository.saveArchetype(new Archetype(a.getId(), a.getName(), a.getHitDice(), a.getPrimaryAbility(),
                        a.getSavingThrowProficiencies(), a.getArmorProficiencies(), a.getWeaponProficiencies(),
                        a.getSpellcastingType(), a.getSpellcastingAbility(), a.getRuleset(), a.getSource(),
                        a.getOwnerId(), a.getSubclassLevel(), a.getSpellPreparationType(),
                        a.getTavernId(), a.getModerationStatus(), a.getModuleTag(), now));
            }
            case "subclasses" -> {
                Subclass sc = requireActiveSubclass(tavernId, id);
                auth.verifyWritePermission(actor, sc.getOwnerId());
                repository.saveSubclass(new Subclass(sc.getId(), sc.getArchetypeId(), sc.getRuleset(), sc.getSlug(),
                        sc.getNameEn(), sc.getName(), sc.getDescription(), sc.getSource(), sc.getOwnerId(),
                        sc.getSpellcastingType(), sc.getSpellcastingAbility(), sc.getSpellPreparationType(),
                        sc.getTavernId(), sc.getModerationStatus(), sc.getModuleTag(), now));
            }
            case "lineages" -> {
                Lineage l = requireActiveLineage(tavernId, id);
                auth.verifyWritePermission(actor, l.getOwnerId());
                repository.saveLineage(new Lineage(l.getId(), l.getName(), l.getDescription(), l.getSpeed(),
                        l.getSize(), l.getAbilityBonuses(), l.getTraitsSummary(), l.getRuleset(), l.getSource(),
                        l.getOwnerId(), l.getTavernId(), l.getModerationStatus(), l.getModuleTag(), now));
            }
            case "status-effects" -> {
                StatusEffect se = requireActiveStatusEffect(tavernId, id);
                auth.verifyWritePermission(actor, se.ownerId());
                repository.saveStatusEffect(new StatusEffect(se.id(), se.ruleset(), se.slug(), se.nameEn(),
                        se.name(), se.description(), se.skipsTurn(), se.blocksActions(), se.blocksReactions(),
                        se.blocksMovement(), se.breaksConcentration(), se.modifiers(), se.source(), se.ownerId(),
                        se.tavernId(), se.moderationStatus(), se.moduleTag(), now));
            }
            default -> throw new CharacterValidationException("Unsupported homebrew category: " + category);
        }
    }

    @Override
    public TavernHomebrewEntryResponse approveEntry(UUID actorUserId, UUID tavernId, String category, UUID id) {
        return moderateEntry(actorUserId, tavernId, category, id, ModerationStatus.PUBLISHED);
    }

    @Override
    public TavernHomebrewEntryResponse rejectEntry(UUID actorUserId, UUID tavernId, String category, UUID id) {
        return moderateEntry(actorUserId, tavernId, category, id, ModerationStatus.REJECTED);
    }

    private TavernHomebrewEntryResponse moderateEntry(UUID actorUserId, UUID tavernId, String category, UUID id, ModerationStatus targetStatus) {
        auth.requireManager(tavernId, actorUserId);
        return switch (normalizeCategory(category)) {
            case "spells" -> {
                Spell s = requireActiveSpell(tavernId, id);
                yield toResponse(repository.saveSpell(new Spell(s.getId(), s.getRuleset(), s.getSlug(), s.getNameEn(),
                        s.getName(), s.getLevel(), s.getSchool(), s.getCastingTime(), s.getRangeArea(),
                        s.getComponents(), s.getDuration(), s.getDescription(), s.getSource(), s.getOwnerId(),
                        s.getMechanics(), s.getTavernId(), targetStatus, s.getModuleTag(), null)));
            }
            case "feats" -> {
                Feat f = requireActiveFeat(tavernId, id);
                yield toResponse(repository.saveFeat(new Feat(f.getId(), f.getRuleset(), f.getSlug(), f.getNameEn(),
                        f.getName(), f.getPrerequisites(), f.getDescription(), f.getSource(), f.getOwnerId(),
                        f.getFeatType(), f.getMechanicalEffects(), f.getTavernId(), targetStatus, f.getModuleTag(), null)));
            }
            case "items" -> {
                Item i = requireActiveItem(tavernId, id);
                yield toResponse(repository.saveItem(new Item(i.getId(), i.getRuleset(), i.getSlug(), i.getNameEn(),
                        i.getName(), i.getItemCategory(), i.getItemType(), i.getRarity(), i.isAttunement(),
                        i.getCost(), i.getWeight(), i.getDescription(), i.getSource(), i.getOwnerId(),
                        i.getMechanicalProperties(), i.getDefaultSlot(), i.getTavernId(), targetStatus, i.getModuleTag(), null)));
            }
            case "archetypes" -> {
                Archetype a = requireActiveArchetype(tavernId, id);
                yield toResponse(repository.saveArchetype(new Archetype(a.getId(), a.getName(), a.getHitDice(),
                        a.getPrimaryAbility(), a.getSavingThrowProficiencies(), a.getArmorProficiencies(),
                        a.getWeaponProficiencies(), a.getSpellcastingType(), a.getSpellcastingAbility(),
                        a.getRuleset(), a.getSource(), a.getOwnerId(), a.getSubclassLevel(),
                        a.getSpellPreparationType(), a.getTavernId(), targetStatus, a.getModuleTag(), null)));
            }
            case "subclasses" -> {
                Subclass sc = requireActiveSubclass(tavernId, id);
                yield toResponse(repository.saveSubclass(new Subclass(sc.getId(), sc.getArchetypeId(), sc.getRuleset(),
                        sc.getSlug(), sc.getNameEn(), sc.getName(), sc.getDescription(), sc.getSource(),
                        sc.getOwnerId(), sc.getSpellcastingType(), sc.getSpellcastingAbility(),
                        sc.getSpellPreparationType(), sc.getTavernId(), targetStatus, sc.getModuleTag(), null)));
            }
            case "lineages" -> {
                Lineage l = requireActiveLineage(tavernId, id);
                yield toResponse(repository.saveLineage(new Lineage(l.getId(), l.getName(), l.getDescription(),
                        l.getSpeed(), l.getSize(), l.getAbilityBonuses(), l.getTraitsSummary(), l.getRuleset(),
                        l.getSource(), l.getOwnerId(), l.getTavernId(), targetStatus, l.getModuleTag(), null)));
            }
            case "status-effects" -> {
                StatusEffect se = requireActiveStatusEffect(tavernId, id);
                yield toResponse(repository.saveStatusEffect(new StatusEffect(se.id(), se.ruleset(), se.slug(),
                        se.nameEn(), se.name(), se.description(), se.skipsTurn(), se.blocksActions(),
                        se.blocksReactions(), se.blocksMovement(), se.breaksConcentration(), se.modifiers(),
                        se.source(), se.ownerId(), se.tavernId(), targetStatus, se.moduleTag(), null)));
            }
            default -> throw new CharacterValidationException("Unsupported homebrew category: " + category);
        };
    }

    @Override
    @Transactional(readOnly = true)
    public TavernPendingQueueResponse listPendingQueue(UUID actorUserId, UUID tavernId) {
        auth.requireManager(tavernId, actorUserId);
        List<UUID> ids = List.of(tavernId);
        return new TavernPendingQueueResponse(
                repository.findTavernSpells(ids, ModerationStatus.PENDING, null, null, 100).stream().map(this::toResponse).toList(),
                repository.findTavernFeats(ids, ModerationStatus.PENDING, null, null, 100).stream().map(this::toResponse).toList(),
                repository.findTavernItems(ids, ModerationStatus.PENDING, null, null, 100).stream().map(this::toResponse).toList(),
                repository.findTavernArchetypes(ids, ModerationStatus.PENDING, null, null, 100).stream().map(this::toResponse).toList(),
                repository.findTavernSubclasses(ids, ModerationStatus.PENDING, null, null, 100).stream().map(this::toResponse).toList(),
                repository.findTavernLineages(ids, ModerationStatus.PENDING, null, null, 100).stream().map(this::toResponse).toList(),
                repository.findTavernStatusEffects(ids, ModerationStatus.PENDING, null, null, 100).stream().map(this::toResponse).toList()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<TavernHomebrewEntryResponse> listTavernCatalog(UUID actorUserId, UUID tavernId, String category, String moduleTag, String q, int limit) {
        auth.requireReadAccess(tavernId, actorUserId);
        return queryCatalog(List.of(tavernId), category, moduleTag, q, limit);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TavernHomebrewEntryResponse> listModularCatalog(UUID actorUserId, List<UUID> tavernIds, String category, String moduleTag, String q, int limit) {
        List<UUID> accessibleIds = auth.resolveAccessibleCatalogTaverns(actorUserId, tavernIds);
        if (accessibleIds.isEmpty()) {
            return List.of();
        }
        return queryCatalog(accessibleIds, category, moduleTag, q, limit);
    }

    private List<TavernHomebrewEntryResponse> queryCatalog(List<UUID> tavernIds, String category, String moduleTag, String q, int limit) {
        int clampedLimit = Math.min(100, Math.max(1, limit));
        if (category != null && !category.isBlank()) {
            return switch (normalizeCategory(category)) {
                case "spells" -> repository.findTavernSpells(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList();
                case "feats" -> repository.findTavernFeats(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList();
                case "items" -> repository.findTavernItems(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList();
                case "archetypes" -> repository.findTavernArchetypes(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList();
                case "subclasses" -> repository.findTavernSubclasses(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList();
                case "lineages" -> repository.findTavernLineages(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList();
                case "status-effects" -> repository.findTavernStatusEffects(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList();
                default -> throw new CharacterValidationException("Unsupported homebrew category: " + category);
            };
        }
        List<TavernHomebrewEntryResponse> all = new ArrayList<>();
        all.addAll(repository.findTavernSpells(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList());
        all.addAll(repository.findTavernFeats(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList());
        all.addAll(repository.findTavernItems(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList());
        all.addAll(repository.findTavernArchetypes(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList());
        all.addAll(repository.findTavernSubclasses(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList());
        all.addAll(repository.findTavernLineages(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList());
        all.addAll(repository.findTavernStatusEffects(tavernIds, ModerationStatus.PUBLISHED, moduleTag, q, clampedLimit).stream().map(this::toResponse).toList());
        return all;
    }

    private Spell requireActiveSpell(UUID tavernId, UUID id) {
        Spell s = repository.findSpellById(id).orElseThrow(() -> new TavernNotFoundException("Spell not found: " + id));
        auth.verifyBelongsToTavern(s.getTavernId(), tavernId);
        if (s.isDeleted()) throw new TavernNotFoundException("Spell was deleted: " + id);
        return s;
    }

    private Feat requireActiveFeat(UUID tavernId, UUID id) {
        Feat f = repository.findFeatById(id).orElseThrow(() -> new TavernNotFoundException("Feat not found: " + id));
        auth.verifyBelongsToTavern(f.getTavernId(), tavernId);
        if (f.isDeleted()) throw new TavernNotFoundException("Feat was deleted: " + id);
        return f;
    }

    private Item requireActiveItem(UUID tavernId, UUID id) {
        Item i = repository.findItemById(id).orElseThrow(() -> new TavernNotFoundException("Item not found: " + id));
        auth.verifyBelongsToTavern(i.getTavernId(), tavernId);
        if (i.isDeleted()) throw new TavernNotFoundException("Item was deleted: " + id);
        return i;
    }

    private Archetype requireActiveArchetype(UUID tavernId, UUID id) {
        Archetype a = repository.findArchetypeById(id).orElseThrow(() -> new TavernNotFoundException("Archetype not found: " + id));
        auth.verifyBelongsToTavern(a.getTavernId(), tavernId);
        if (a.isDeleted()) throw new TavernNotFoundException("Archetype was deleted: " + id);
        return a;
    }

    private Subclass requireActiveSubclass(UUID tavernId, UUID id) {
        Subclass sc = repository.findSubclassById(id).orElseThrow(() -> new TavernNotFoundException("Subclass not found: " + id));
        auth.verifyBelongsToTavern(sc.getTavernId(), tavernId);
        if (sc.isDeleted()) throw new TavernNotFoundException("Subclass was deleted: " + id);
        return sc;
    }

    private Lineage requireActiveLineage(UUID tavernId, UUID id) {
        Lineage l = repository.findLineageById(id).orElseThrow(() -> new TavernNotFoundException("Lineage not found: " + id));
        auth.verifyBelongsToTavern(l.getTavernId(), tavernId);
        if (l.isDeleted()) throw new TavernNotFoundException("Lineage was deleted: " + id);
        return l;
    }

    private StatusEffect requireActiveStatusEffect(UUID tavernId, UUID id) {
        StatusEffect se = repository.findStatusEffectById(id).orElseThrow(() -> new TavernNotFoundException("StatusEffect not found: " + id));
        auth.verifyBelongsToTavern(se.tavernId(), tavernId);
        if (se.isDeleted()) throw new TavernNotFoundException("StatusEffect was deleted: " + id);
        return se;
    }

    private TavernHomebrewEntryResponse toResponse(Spell s) {
        return new TavernHomebrewEntryResponse(s.getId(), "spells", s.getTavernId(), s.getOwnerId(), s.getModerationStatus(), s.getModuleTag(), SpellDto.fromDomain(s));
    }

    private TavernHomebrewEntryResponse toResponse(Feat f) {
        return new TavernHomebrewEntryResponse(f.getId(), "feats", f.getTavernId(), f.getOwnerId(), f.getModerationStatus(), f.getModuleTag(), FeatDto.fromDomain(f));
    }

    private TavernHomebrewEntryResponse toResponse(Item i) {
        return new TavernHomebrewEntryResponse(i.getId(), "items", i.getTavernId(), i.getOwnerId(), i.getModerationStatus(), i.getModuleTag(), ItemDto.fromDomain(i));
    }

    private TavernHomebrewEntryResponse toResponse(Archetype a) {
        return new TavernHomebrewEntryResponse(a.getId(), "archetypes", a.getTavernId(), a.getOwnerId(), a.getModerationStatus(), a.getModuleTag(), ArchetypeDto.fromDomain(a));
    }

    private TavernHomebrewEntryResponse toResponse(Subclass sc) {
        return new TavernHomebrewEntryResponse(sc.getId(), "subclasses", sc.getTavernId(), sc.getOwnerId(), sc.getModerationStatus(), sc.getModuleTag(), SubclassDto.fromDomain(sc));
    }

    private TavernHomebrewEntryResponse toResponse(Lineage l) {
        return new TavernHomebrewEntryResponse(l.getId(), "lineages", l.getTavernId(), l.getOwnerId(), l.getModerationStatus(), l.getModuleTag(), LineageDto.fromDomain(l));
    }

    private TavernHomebrewEntryResponse toResponse(StatusEffect se) {
        StatusEffectDto dto = new StatusEffectDto(
                se.id(), se.ruleset(), se.slug(), se.nameEn(), se.name(), se.description(),
                se.skipsTurn(), se.blocksActions(), se.blocksReactions(), se.blocksMovement(),
                se.breaksConcentration(), se.modifiers(), se.source(), se.ownerId()
        );
        return new TavernHomebrewEntryResponse(se.id(), "status-effects", se.tavernId(), se.ownerId(), se.moderationStatus(), se.moduleTag(), dto);
    }

    private static String normalizeCategory(String category) {
        if (category == null) return "";
        String lower = category.trim().toLowerCase(Locale.ROOT);
        return "classes".equals(lower) ? "archetypes" : lower;
    }

    private static String normalizeTag(String tag) {
        if (tag == null || tag.isBlank()) return null;
        String trimmed = tag.trim();
        if (trimmed.length() > 80) {
            throw new CharacterValidationException("moduleTag must not exceed 80 characters");
        }
        return trimmed;
    }

    private static String nonBlankOrDefault(String value, String fallback) {
        return (value != null && !value.isBlank()) ? value.trim() : fallback;
    }

    private static String toSlug(String input) {
        String nowhitespace = WHITESPACE.matcher(input).replaceAll("-");
        String normalized = Normalizer.normalize(nowhitespace, Normalizer.Form.NFD);
        String slug = NONLATIN.matcher(normalized).replaceAll("");
        return slug.toLowerCase(Locale.ROOT).replaceAll("-+", "-").replaceAll("(^-|-$)", "");
    }
}
