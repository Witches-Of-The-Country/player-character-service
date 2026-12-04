package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import com.dungeoneer.playerCharacter.domain.model.Spell;
import com.dungeoneer.playerCharacter.domain.model.SpellMechanics;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "spells", schema = "player_character")
public class SpellJpaEntity {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true)
            .configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS, true);

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "ruleset", length = 20, nullable = false)
    private Ruleset ruleset;

    @Column(name = "slug", length = 150, nullable = false)
    private String slug;

    @Column(name = "name_en", length = 150, nullable = false)
    private String nameEn;

    @Column(name = "name", length = 150, nullable = false)
    private String name;

    @Column(name = "level", nullable = false)
    private int level;

    @Column(name = "school", length = 50, nullable = false)
    private String school;

    @Column(name = "casting_time", length = 100)
    private String castingTime;

    @Column(name = "range_area", length = 150)
    private String rangeArea;

    @Column(name = "components", length = 255)
    private String components;

    @Column(name = "duration", length = 150)
    private String duration;

    @Column(name = "description", columnDefinition = "TEXT", nullable = false)
    private String description;

    @Column(name = "source", length = 20, nullable = false)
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

    @Column(name = "mechanical_properties", columnDefinition = "jsonb", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private String mechanicalProperties = "{}";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public SpellJpaEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Ruleset getRuleset() {
        return ruleset;
    }

    public void setRuleset(Ruleset ruleset) {
        this.ruleset = ruleset;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getNameEn() {
        return nameEn;
    }

    public void setNameEn(String nameEn) {
        this.nameEn = nameEn;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public String getSchool() {
        return school;
    }

    public void setSchool(String school) {
        this.school = school;
    }

    public String getCastingTime() {
        return castingTime;
    }

    public void setCastingTime(String castingTime) {
        this.castingTime = castingTime;
    }

    public String getRangeArea() {
        return rangeArea;
    }

    public void setRangeArea(String rangeArea) {
        this.rangeArea = rangeArea;
    }

    public String getComponents() {
        return components;
    }

    public void setComponents(String components) {
        this.components = components;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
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

    public void setOwnerId(UUID ownerId) {
        this.ownerId = ownerId;
    }

    public String getMechanicalProperties() {
        return mechanicalProperties;
    }

    public void setMechanicalProperties(String mechanicalProperties) {
        this.mechanicalProperties = mechanicalProperties != null ? mechanicalProperties : "{}";
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Spell toDomain() {
        return new Spell(
                this.id,
                this.ruleset,
                this.slug,
                this.nameEn,
                this.name,
                this.level,
                this.school,
                this.castingTime,
                this.rangeArea,
                this.components,
                this.duration,
                this.description,
                this.source,
                this.ownerId,
                deserializeMechanics(this.mechanicalProperties),
                this.tavernId,
                this.moderationStatus,
                this.moduleTag,
                this.deletedAt
        );
    }

    public static String serializeMechanics(SpellMechanics mechanics) {
        if (mechanics == null || mechanics.equals(SpellMechanics.empty())) {
            return "{}";
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(mechanics);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    public static SpellMechanics deserializeMechanics(String json) {
        if (json == null || json.isBlank() || json.trim().equals("{}")) {
            return SpellMechanics.empty();
        }
        try {
            JsonNode root = OBJECT_MAPPER.readTree(json);
            if (root == null || !root.isObject()) {
                return SpellMechanics.empty();
            }
            ObjectNode obj = (ObjectNode) root;
            if (!obj.has("attackType") || obj.get("attackType").isNull()) {
                obj.put("attackType", SpellMechanics.AttackType.NONE.name());
            }
            if (!obj.has("saveEffect") || obj.get("saveEffect").isNull()) {
                obj.put("saveEffect", SpellMechanics.SaveEffect.NONE.name());
            }
            normalizeRollArray(obj, "damageRolls");
            normalizeRollArray(obj, "healingRolls");
            normalizeRollArray(obj, "tempHpRolls");

            SpellMechanics parsed = OBJECT_MAPPER.treeToValue(obj, SpellMechanics.class);
            if (parsed == null) {
                return SpellMechanics.empty();
            }
            return new SpellMechanics(
                    parsed.attackType() != null ? parsed.attackType() : SpellMechanics.AttackType.NONE,
                    parsed.saveAbility(),
                    parsed.saveEffect() != null ? parsed.saveEffect() : SpellMechanics.SaveEffect.NONE,
                    parsed.damageRolls(),
                    parsed.healingRolls(),
                    parsed.tempHpRolls(),
                    parsed.higherLevelsDescription()
            );
        } catch (Exception e) {
            return SpellMechanics.empty();
        }
    }

    private static void normalizeRollArray(ObjectNode obj, String fieldName) {
        JsonNode arr = obj.get(fieldName);
        if (arr == null || !arr.isArray()) {
            return;
        }
        for (JsonNode elem : (ArrayNode) arr) {
            if (elem instanceof ObjectNode rollNode && rollNode.has("diceType")) {
                JsonNode dt = rollNode.get("diceType");
                if (dt.isNumber()) {
                    rollNode.put("diceType", "D" + dt.asInt());
                } else if (dt.isTextual()) {
                    String text = dt.asText().trim().toUpperCase();
                    if (text.matches("\\d+")) {
                        rollNode.put("diceType", "D" + text);
                    } else if (!text.isEmpty()) {
                        rollNode.put("diceType", text);
                    }
                }
            }
        }
    }
}
