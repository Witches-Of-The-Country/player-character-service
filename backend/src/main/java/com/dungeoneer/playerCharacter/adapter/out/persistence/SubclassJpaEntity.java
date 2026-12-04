package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.playerCharacter.domain.model.SpellPreparationType;
import com.dungeoneer.playerCharacter.domain.model.SpellcastingType;
import com.dungeoneer.playerCharacter.domain.model.Subclass;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subclasses", schema = "player_character")
public class SubclassJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "archetype_id", nullable = false)
    private UUID archetypeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "ruleset", length = 20, nullable = false)
    private Ruleset ruleset;

    @Column(name = "slug", length = 120, nullable = false)
    private String slug;

    @Column(name = "name_en", length = 120, nullable = false)
    private String nameEn;

    @Column(name = "name", length = 120, nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT", nullable = false)
    private String description;

    @Column(name = "source", length = 50, nullable = false)
    private String source = "SRD";

    @Column(name = "owner_id")
    private UUID ownerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "spellcasting_type", length = 20)
    private SpellcastingType spellcastingType;

    @Column(name = "spellcasting_ability", length = 10)
    private String spellcastingAbility;

    @Enumerated(EnumType.STRING)
    @Column(name = "spell_preparation_type", length = 20)
    private SpellPreparationType spellPreparationType;

    @Column(name = "tavern_id")
    private UUID tavernId;

    @Enumerated(EnumType.STRING)
    @Column(name = "moderation_status", length = 30)
    private ModerationStatus moderationStatus;

    @Column(name = "module_tag", length = 80)
    private String moduleTag;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public SubclassJpaEntity() {
    }

    public SubclassJpaEntity(
            UUID id,
            UUID archetypeId,
            Ruleset ruleset,
            String slug,
            String nameEn,
            String name,
            String description,
            String source,
            UUID ownerId
    ) {
        this(id, archetypeId, ruleset, slug, nameEn, name, description, source, ownerId, null, null, null);
    }

    public SubclassJpaEntity(
            UUID id,
            UUID archetypeId,
            Ruleset ruleset,
            String slug,
            String nameEn,
            String name,
            String description,
            String source,
            UUID ownerId,
            SpellcastingType spellcastingType,
            String spellcastingAbility,
            SpellPreparationType spellPreparationType
    ) {
        this.id = id;
        this.archetypeId = archetypeId;
        this.ruleset = ruleset;
        this.slug = slug;
        this.nameEn = nameEn;
        this.name = name;
        this.description = description;
        this.source = source;
        this.ownerId = ownerId;
        this.spellcastingType = spellcastingType;
        this.spellcastingAbility = spellcastingAbility;
        this.spellPreparationType = spellPreparationType;
    }

    public static SubclassJpaEntity fromDomain(Subclass subclass) {
        SubclassJpaEntity entity = new SubclassJpaEntity(
                subclass.getId(),
                subclass.getArchetypeId(),
                subclass.getRuleset(),
                subclass.getSlug(),
                subclass.getNameEn(),
                subclass.getName(),
                subclass.getDescription(),
                subclass.getSource(),
                subclass.getOwnerId(),
                subclass.getSpellcastingType(),
                subclass.getSpellcastingAbility(),
                subclass.getSpellPreparationType()
        );
        entity.setTavernId(subclass.getTavernId());
        entity.setModerationStatus(subclass.getModerationStatus());
        entity.setModuleTag(subclass.getModuleTag());
        entity.setDeletedAt(subclass.getDeletedAt());
        return entity;
    }

    public Subclass toDomain() {
        return new Subclass(
                this.id,
                this.archetypeId,
                this.ruleset,
                this.slug,
                this.nameEn,
                this.name,
                this.description,
                this.source,
                this.ownerId,
                this.spellcastingType,
                this.spellcastingAbility,
                this.spellPreparationType,
                this.tavernId,
                this.moderationStatus,
                this.moduleTag,
                this.deletedAt
        );
    }

    public UUID getId() {
        return id;
    }

    public UUID getArchetypeId() {
        return archetypeId;
    }

    public Ruleset getRuleset() {
        return ruleset;
    }

    public String getSlug() {
        return slug;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getSource() {
        return source;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public UUID getTavernId() {
        return tavernId;
    }

    public void setTavernId(UUID tavernId) {
        this.tavernId = tavernId;
    }

    public ModerationStatus getModerationStatus() {
        return moderationStatus;
    }

    public void setModerationStatus(ModerationStatus moderationStatus) {
        this.moderationStatus = moderationStatus;
    }

    public String getModuleTag() {
        return moduleTag;
    }

    public void setModuleTag(String moduleTag) {
        this.moduleTag = moduleTag;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant deletedAt) {
        this.deletedAt = deletedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
