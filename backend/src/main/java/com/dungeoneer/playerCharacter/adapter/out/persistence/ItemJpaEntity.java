package com.dungeoneer.playerCharacter.adapter.out.persistence;

import com.dungeoneer.playerCharacter.domain.model.ArmorCategory;
import com.dungeoneer.playerCharacter.domain.model.ArmorMechanics;
import com.dungeoneer.playerCharacter.domain.model.ConsumableEffectType;
import com.dungeoneer.playerCharacter.domain.model.ConsumableMechanics;
import com.dungeoneer.playerCharacter.domain.model.DamageRoll;
import com.dungeoneer.playerCharacter.domain.model.DamageType;
import com.dungeoneer.playerCharacter.domain.model.EmptyItemMechanics;
import com.dungeoneer.playerCharacter.domain.model.EquipmentSlot;
import com.dungeoneer.playerCharacter.domain.model.Item;
import com.dungeoneer.playerCharacter.domain.model.ItemGrantedAction;
import com.dungeoneer.playerCharacter.domain.model.ItemMechanics;
import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import com.dungeoneer.playerCharacter.domain.model.WeaponMechanics;
import com.dungeoneer.playerCharacter.domain.model.WeaponProperty;
import com.dungeoneer.playerCharacter.domain.model.WondrousMechanics;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "items", schema = "player_character")
public class ItemJpaEntity {

    private static final ObjectMapper OBJECT_MAPPER = PersistenceJsonMapper.INSTANCE;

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

    @Column(name = "item_category", length = 30, nullable = false)
    private String itemCategory;

    @Column(name = "item_type", length = 50, nullable = false)
    private String itemType;

    @Column(name = "rarity", length = 30, nullable = false)
    private String rarity = "NONE";

    @Column(name = "attunement", nullable = false)
    private boolean attunement = false;

    @Column(name = "cost", length = 50)
    private String cost;

    @Column(name = "weight", length = 30)
    private String weight;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "default_slot", length = 32)
    private EquipmentSlot defaultSlot;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public ItemJpaEntity() {
    }

    public ItemJpaEntity(
            UUID id,
            Ruleset ruleset,
            String slug,
            String nameEn,
            String name,
            String itemCategory,
            String itemType,
            String rarity,
            boolean attunement,
            String cost,
            String weight,
            String description,
            String source,
            UUID ownerId,
            String mechanicalProperties
    ) {
        this(id, ruleset, slug, nameEn, name, itemCategory, itemType, rarity, attunement, cost, weight, description, source, ownerId, mechanicalProperties, null);
    }

    public ItemJpaEntity(
            UUID id,
            Ruleset ruleset,
            String slug,
            String nameEn,
            String name,
            String itemCategory,
            String itemType,
            String rarity,
            boolean attunement,
            String cost,
            String weight,
            String description,
            String source,
            UUID ownerId,
            String mechanicalProperties,
            EquipmentSlot defaultSlot
    ) {
        this.id = id;
        this.ruleset = ruleset;
        this.slug = slug;
        this.nameEn = nameEn;
        this.name = name;
        this.itemCategory = itemCategory;
        this.itemType = itemType;
        this.rarity = rarity != null ? rarity : "NONE";
        this.attunement = attunement;
        this.cost = cost;
        this.weight = weight;
        this.description = description;
        this.source = source != null ? source : "SRD";
        this.ownerId = ownerId;
        this.mechanicalProperties = mechanicalProperties != null ? mechanicalProperties : "{}";
        this.defaultSlot = defaultSlot;
    }

    public static ItemJpaEntity fromDomain(Item item) {
        String json = serializeMechanics(item.getMechanicalProperties());
        ItemJpaEntity entity = new ItemJpaEntity(
                item.getId(),
                item.getRuleset(),
                item.getSlug(),
                item.getNameEn(),
                item.getName(),
                item.getItemCategory(),
                item.getItemType(),
                item.getRarity(),
                item.isAttunement(),
                item.getCost(),
                item.getWeight(),
                item.getDescription(),
                item.getSource(),
                item.getOwnerId(),
                json,
                item.getDefaultSlot()
        );
        entity.setTavernId(item.getTavernId());
        entity.setModerationStatus(item.getModerationStatus());
        entity.setModuleTag(item.getModuleTag());
        entity.setDeletedAt(item.getDeletedAt());
        return entity;
    }

    public Item toDomain() {
        ItemMechanics mechanics = deserializeMechanics(this.mechanicalProperties);
        return new Item(
                this.id,
                this.ruleset,
                this.slug,
                this.nameEn,
                this.name,
                this.itemCategory,
                this.itemType,
                this.rarity,
                this.attunement,
                this.cost,
                this.weight,
                this.description,
                this.source,
                this.ownerId,
                mechanics,
                this.defaultSlot,
                this.tavernId,
                this.moderationStatus,
                this.moduleTag,
                this.deletedAt
        );
    }

    public static String serializeMechanics(ItemMechanics mechanics) {
        if (mechanics == null || mechanics instanceof EmptyItemMechanics) {
            return "{}";
        }
        try {
            com.fasterxml.jackson.databind.node.ObjectNode node = OBJECT_MAPPER.valueToTree(mechanics);
            if (mechanics instanceof WeaponMechanics) {
                node.put("type", "WEAPON");
            } else if (mechanics instanceof ArmorMechanics) {
                node.put("type", "ARMOR");
            } else if (mechanics instanceof ConsumableMechanics) {
                node.put("type", "CONSUMABLE");
            } else if (mechanics instanceof WondrousMechanics) {
                node.put("type", "WONDROUS");
            }
            return OBJECT_MAPPER.writeValueAsString(node);
        } catch (Exception e) {
            return "{}";
        }
    }

    public static ItemMechanics deserializeMechanics(String json) {
        if (json == null || json.isBlank() || json.trim().equals("{}")) {
            return new EmptyItemMechanics();
        }
        try {
            JsonNode node = OBJECT_MAPPER.readTree(json);
            String type = null;
            if (node.has("type") && !node.get("type").isNull()) {
                type = node.get("type").asText();
            } else if (node.has("damageRolls") || node.has("versatileDice") || node.has("properties")) {
                type = "WEAPON";
            } else if (node.has("armorCategory") || node.has("baseAc")) {
                type = "ARMOR";
            } else if (node.has("effectType")) {
                type = "CONSUMABLE";
            } else if (node.has("abilityOverrides") || node.has("abilityBonuses") || node.has("acBonus") || node.has("savingThrowBonus")) {
                type = "WONDROUS";
            }

            if (type == null) {
                return new EmptyItemMechanics();
            }
            if ("WEAPON".equalsIgnoreCase(type)) {
                List<DamageRoll> rolls = new ArrayList<>();
                if (node.has("damageRolls") && node.get("damageRolls").isArray()) {
                    for (JsonNode rollNode : node.get("damageRolls")) {
                        String formula = rollNode.has("diceFormula") ? rollNode.get("diceFormula").asText() : "1d4";
                        String dTypeStr = rollNode.has("damageType") ? rollNode.get("damageType").asText() : "SLASHING";
                        DamageType damageType;
                        try {
                            damageType = DamageType.valueOf(dTypeStr.toUpperCase());
                        } catch (Exception ex) {
                            damageType = DamageType.SLASHING;
                        }
                        boolean conditional = rollNode.has("conditional") && rollNode.get("conditional").asBoolean(false);
                        String conditionNote = rollNode.has("conditionNote") && !rollNode.get("conditionNote").isNull()
                                ? rollNode.get("conditionNote").asText()
                                : null;
                        rolls.add(new DamageRoll(formula, damageType, conditional, conditionNote));
                    }
                }
                if (rolls.isEmpty()) {
                    rolls.add(new DamageRoll("1d4", DamageType.BLUDGEONING));
                }
                String versatile = node.has("versatileDice") && !node.get("versatileDice").isNull()
                        ? node.get("versatileDice").asText()
                        : null;
                int magic = node.has("magicBonus") ? node.get("magicBonus").asInt(0) : 0;
                List<WeaponProperty> props = new ArrayList<>();
                if (node.has("properties") && node.get("properties").isArray()) {
                    for (JsonNode pNode : node.get("properties")) {
                        try {
                            props.add(WeaponProperty.valueOf(pNode.asText().toUpperCase()));
                        } catch (Exception ignored) {
                        }
                    }
                }
                String range = node.has("range") && !node.get("range").isNull()
                        ? node.get("range").asText()
                        : null;
                List<ItemGrantedAction> actions = new ArrayList<>();
                if (node.has("actions") && node.get("actions").isArray()) {
                    for (JsonNode actNode : node.get("actions")) {
                        try {
                            actions.add(OBJECT_MAPPER.treeToValue(actNode, ItemGrantedAction.class));
                        } catch (Exception ignored) {
                        }
                    }
                }
                return new WeaponMechanics(rolls, versatile, magic, props, range, actions);
            } else if ("ARMOR".equalsIgnoreCase(type)) {
                String catStr = node.has("armorCategory") ? node.get("armorCategory").asText() : "LIGHT";
                ArmorCategory category;
                try {
                    category = ArmorCategory.valueOf(catStr.toUpperCase());
                } catch (Exception ex) {
                    category = ArmorCategory.LIGHT;
                }
                int baseAc = node.has("baseAc") ? node.get("baseAc").asInt(10) : 10;
                int magic = node.has("magicBonus") ? node.get("magicBonus").asInt(0) : 0;
                int req = node.has("strengthRequirement") ? node.get("strengthRequirement").asInt(0) : 0;
                boolean stealth = node.has("stealthDisadvantage") && node.get("stealthDisadvantage").asBoolean(false);
                return new ArmorMechanics(category, baseAc, magic, req, stealth);
            } else if ("CONSUMABLE".equalsIgnoreCase(type)) {
                String effStr = node.has("effectType") ? node.get("effectType").asText() : "BUFF_UTILITY";
                ConsumableEffectType effectType;
                try {
                    effectType = ConsumableEffectType.valueOf(effStr.toUpperCase());
                } catch (Exception ex) {
                    effectType = ConsumableEffectType.BUFF_UTILITY;
                }
                String formula = node.has("diceFormula") && !node.get("diceFormula").isNull()
                        ? node.get("diceFormula").asText()
                        : null;
                String desc = node.has("effectDescription") ? node.get("effectDescription").asText() : "";
                return new ConsumableMechanics(effectType, formula, desc);
            } else if ("WONDROUS".equalsIgnoreCase(type)) {
                Map<String, Integer> abilityBonuses = new LinkedHashMap<>();
                if (node.has("abilityBonuses") && node.get("abilityBonuses").isObject()) {
                    node.get("abilityBonuses").fields().forEachRemaining(entry ->
                            abilityBonuses.put(entry.getKey().toUpperCase(), entry.getValue().asInt(0))
                    );
                }
                Map<String, Integer> abilityOverrides = new LinkedHashMap<>();
                if (node.has("abilityOverrides") && node.get("abilityOverrides").isObject()) {
                    node.get("abilityOverrides").fields().forEachRemaining(entry ->
                            abilityOverrides.put(entry.getKey().toUpperCase(), entry.getValue().asInt(10))
                    );
                }
                int acBonus = node.has("acBonus") ? node.get("acBonus").asInt(0) : 0;
                int savingThrowBonus = node.has("savingThrowBonus") ? node.get("savingThrowBonus").asInt(0) : 0;
                return new WondrousMechanics(abilityBonuses, abilityOverrides, acBonus, savingThrowBonus);
            }
        } catch (Exception e) {
            // fallback
        }
        return new EmptyItemMechanics();
    }

    public UUID getId() {
        return id;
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

    public String getItemCategory() {
        return itemCategory;
    }

    public String getItemType() {
        return itemType;
    }

    public String getRarity() {
        return rarity;
    }

    public boolean isAttunement() {
        return attunement;
    }

    public String getCost() {
        return cost;
    }

    public String getWeight() {
        return weight;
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

    public String getMechanicalProperties() {
        return mechanicalProperties;
    }

    public void setMechanicalProperties(String mechanicalProperties) {
        this.mechanicalProperties = mechanicalProperties;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
