package com.dungeoneer.playerCharacter.domain.model;

import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class CharacterItem {

    private final UUID id;
    private final UUID characterId;
    private final UUID itemId;
    private final int quantity;
    private final boolean equipped;
    private final boolean attuned;
    private final EquipmentSlot equippedSlot;
    private final Map<String, Integer> actionCharges;

    public CharacterItem(UUID id, UUID characterId, UUID itemId, int quantity, boolean equipped, boolean attuned) {
        this(id, characterId, itemId, quantity, equipped, attuned, null, Collections.emptyMap());
    }

    public CharacterItem(UUID id, UUID characterId, UUID itemId, int quantity, boolean equipped, boolean attuned, EquipmentSlot equippedSlot) {
        this(id, characterId, itemId, quantity, equipped, attuned, equippedSlot, Collections.emptyMap());
    }

    public CharacterItem(UUID id, UUID characterId, UUID itemId, int quantity, boolean equipped, boolean attuned, EquipmentSlot equippedSlot, Map<String, Integer> actionCharges) {
        if (itemId == null) {
            throw new CharacterValidationException("ItemId cannot be null.");
        }
        if (quantity < 1) {
            throw new CharacterValidationException("Quantity must be at least 1. Provided: " + quantity);
        }
        this.id = id != null ? id : UUID.randomUUID();
        this.characterId = characterId;
        this.itemId = itemId;
        this.quantity = quantity;
        this.equipped = equipped;
        this.attuned = attuned;
        this.equippedSlot = equipped ? equippedSlot : null;
        this.actionCharges = actionCharges != null ? Collections.unmodifiableMap(new HashMap<>(actionCharges)) : Collections.emptyMap();
    }

    public UUID getId() {
        return id;
    }

    public UUID getCharacterId() {
        return characterId;
    }

    public UUID getItemId() {
        return itemId;
    }

    public int getQuantity() {
        return quantity;
    }

    public boolean isEquipped() {
        return equipped;
    }

    public boolean isAttuned() {
        return attuned;
    }

    public EquipmentSlot getEquippedSlot() {
        return equippedSlot;
    }

    public Map<String, Integer> getActionCharges() {
        return actionCharges;
    }

    public int getChargeForAction(String actionName, int maxCharges) {
        if (actionName == null || !actionCharges.containsKey(actionName)) {
            return maxCharges;
        }
        Integer stored = actionCharges.get(actionName);
        if (stored == null) return maxCharges;
        return Math.max(0, Math.min(maxCharges, stored));
    }

    public CharacterItem consumeActionCharge(String actionName, int maxCharges) {
        int current = getChargeForAction(actionName, maxCharges);
        if (current <= 0) {
            throw new CharacterValidationException("No charges remaining for item action: " + actionName);
        }
        Map<String, Integer> next = new HashMap<>(this.actionCharges);
        next.put(actionName, current - 1);
        return withActionCharges(next);
    }

    public CharacterItem withActionCharges(Map<String, Integer> actionCharges) {
        return new CharacterItem(this.id, this.characterId, this.itemId, this.quantity, this.equipped, this.attuned, this.equippedSlot, actionCharges);
    }

    public CharacterItem withEquipped(boolean equipped) {
        return new CharacterItem(this.id, this.characterId, this.itemId, this.quantity, equipped, this.attuned, equipped ? this.equippedSlot : null, this.actionCharges);
    }

    public CharacterItem withEquipped(boolean equipped, EquipmentSlot equippedSlot) {
        return new CharacterItem(this.id, this.characterId, this.itemId, this.quantity, equipped, this.attuned, equipped ? equippedSlot : null, this.actionCharges);
    }

    public CharacterItem withAttuned(boolean attuned) {
        return new CharacterItem(this.id, this.characterId, this.itemId, this.quantity, this.equipped, attuned, this.equippedSlot, this.actionCharges);
    }

    public CharacterItem withQuantity(int quantity) {
        return new CharacterItem(this.id, this.characterId, this.itemId, quantity, this.equipped, this.attuned, this.equippedSlot, this.actionCharges);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharacterItem that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
