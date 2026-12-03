package com.dungeoneer.playerCharacter.adapter.out.persistence;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "character_spell_slots", schema = "player_character")
public class CharacterSpellSlotJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "character_id", nullable = false)
    private UUID characterId;

    @Column(name = "slot_type", nullable = false, length = 20)
    private String slotType = "STANDARD";

    @Column(name = "spell_level", nullable = false)
    private int spellLevel;

    @Column(name = "slots_max", nullable = false)
    private int slotsMax;

    @Column(name = "slots_used", nullable = false)
    private int slotsUsed;

    @Column(name = "is_manual_override", nullable = false)
    private boolean isManualOverride;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getCharacterId() { return characterId; }
    public void setCharacterId(UUID characterId) { this.characterId = characterId; }
    public String getSlotType() { return slotType; }
    public void setSlotType(String slotType) { this.slotType = slotType; }
    public int getSpellLevel() { return spellLevel; }
    public void setSpellLevel(int spellLevel) { this.spellLevel = spellLevel; }
    public int getSlotsMax() { return slotsMax; }
    public void setSlotsMax(int slotsMax) { this.slotsMax = slotsMax; }
    public int getSlotsUsed() { return slotsUsed; }
    public void setSlotsUsed(int slotsUsed) { this.slotsUsed = slotsUsed; }
    public boolean isManualOverride() { return isManualOverride; }
    public void setManualOverride(boolean manualOverride) { isManualOverride = manualOverride; }
}
