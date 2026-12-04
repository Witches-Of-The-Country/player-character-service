package com.dungeoneer.playerCharacter.application.dto;

import com.dungeoneer.playerCharacter.domain.model.EquipmentSlot;
import com.dungeoneer.playerCharacter.domain.model.Item;
import com.dungeoneer.playerCharacter.domain.model.ItemMechanics;

import java.util.UUID;

public record ItemDto(
        UUID id,
        String ruleset,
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
        ItemMechanics mechanicalProperties,
        EquipmentSlot defaultSlot
) {
    public ItemDto(
            UUID id,
            String ruleset,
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
            ItemMechanics mechanicalProperties
    ) {
        this(id, ruleset, slug, nameEn, name, itemCategory, itemType, rarity, attunement, cost, weight, description, source, mechanicalProperties, null);
    }

    public ItemDto(
            UUID id,
            String ruleset,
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
            String source
    ) {
        this(id, ruleset, slug, nameEn, name, itemCategory, itemType, rarity, attunement, cost, weight, description, source, new com.dungeoneer.playerCharacter.domain.model.EmptyItemMechanics(), null);
    }

    public static ItemDto fromDomain(Item item) {
        return new ItemDto(
                item.getId(),
                item.getRuleset() != null ? item.getRuleset().name() : null,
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
                item.getMechanicalProperties(),
                item.getDefaultSlot()
        );
    }
}
