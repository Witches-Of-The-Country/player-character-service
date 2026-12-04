package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.tavern.domain.model.ModerationStatus;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "status_effects", schema = "player_character")
public class StatusEffectJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 20)
    private String ruleset = "SRD_2014";

    @Column(nullable = false, length = 120)
    private String slug;

    @Column(name = "name_en", nullable = false, length = 120)
    private String nameEn;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description = "";

    @Column(name = "skips_turn", nullable = false)
    private boolean skipsTurn;

    @Column(name = "blocks_actions", nullable = false)
    private boolean blocksActions;

    @Column(name = "blocks_reactions", nullable = false)
    private boolean blocksReactions;

    @Column(name = "blocks_movement", nullable = false)
    private boolean blocksMovement;

    @Column(name = "breaks_concentration", nullable = false)
    private boolean breaksConcentration;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> modifiers = Map.of();

    @Column(nullable = false, length = 20)
    private String source = "SRD";

    @Column(name = "owner_id")
    private UUID ownerId;

    @Column(name = "tavern_id")
    private UUID tavernId;

    @Enumerated(EnumType.STRING)
    @Column(name = "moderation_status", length = 30)
    private ModerationStatus moderationStatus;

    @Column(name = "module_tag", length = 80)
    private String moduleTag;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getRuleset() { return ruleset; }
    public void setRuleset(String ruleset) { this.ruleset = ruleset; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getNameEn() { return nameEn; }
    public void setNameEn(String nameEn) { this.nameEn = nameEn; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isSkipsTurn() { return skipsTurn; }
    public void setSkipsTurn(boolean skipsTurn) { this.skipsTurn = skipsTurn; }
    public boolean isBlocksActions() { return blocksActions; }
    public void setBlocksActions(boolean blocksActions) { this.blocksActions = blocksActions; }
    public boolean isBlocksReactions() { return blocksReactions; }
    public void setBlocksReactions(boolean blocksReactions) { this.blocksReactions = blocksReactions; }
    public boolean isBlocksMovement() { return blocksMovement; }
    public void setBlocksMovement(boolean blocksMovement) { this.blocksMovement = blocksMovement; }
    public boolean isBreaksConcentration() { return breaksConcentration; }
    public void setBreaksConcentration(boolean breaksConcentration) { this.breaksConcentration = breaksConcentration; }
    public Map<String, Object> getModifiers() { return modifiers; }
    public void setModifiers(Map<String, Object> modifiers) { this.modifiers = modifiers; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public UUID getOwnerId() { return ownerId; }
    public void setOwnerId(UUID ownerId) { this.ownerId = ownerId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public UUID getTavernId() { return tavernId; }
    public void setTavernId(UUID tavernId) { this.tavernId = tavernId; }
    public ModerationStatus getModerationStatus() { return moderationStatus; }
    public void setModerationStatus(ModerationStatus moderationStatus) { this.moderationStatus = moderationStatus; }
    public String getModuleTag() { return moduleTag; }
    public void setModuleTag(String moduleTag) { this.moduleTag = moduleTag; }
    public Instant getDeletedAt() { return deletedAt; }
    public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
}
