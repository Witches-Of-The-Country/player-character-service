package com.dungeoneer.playerCharacter.adapter.out.persistence;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "character_spells", schema = "player_character")
public class CharacterSpellJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "character_id", nullable = false)
    private UUID characterId;

    @Column(name = "spell_id", nullable = false)
    private UUID spellId;

    @Column(name = "source_type", nullable = false, length = 30)
    private String sourceType = "CLASS";

    @Column(name = "source_id")
    private UUID sourceId;

    @Column(name = "casting_mode", nullable = false, length = 30)
    private String castingMode = "PREPARED";

    @Column(name = "spellcasting_ability", length = 10)
    private String spellcastingAbility;

    @Column(name = "is_prepared", nullable = false)
    private boolean isPrepared;

    @Column(name = "free_casts_max")
    private Integer freeCastsMax;

    @Column(name = "free_casts_remaining")
    private Integer freeCastsRemaining;

    @Column(name = "reset_on", length = 20)
    private String resetOn;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getCharacterId() { return characterId; }
    public void setCharacterId(UUID characterId) { this.characterId = characterId; }
    public UUID getSpellId() { return spellId; }
    public void setSpellId(UUID spellId) { this.spellId = spellId; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public UUID getSourceId() { return sourceId; }
    public void setSourceId(UUID sourceId) { this.sourceId = sourceId; }
    public String getCastingMode() { return castingMode; }
    public void setCastingMode(String castingMode) { this.castingMode = castingMode; }
    public String getSpellcastingAbility() { return spellcastingAbility; }
    public void setSpellcastingAbility(String spellcastingAbility) { this.spellcastingAbility = spellcastingAbility; }
    public boolean isPrepared() { return isPrepared; }
    public void setPrepared(boolean prepared) { isPrepared = prepared; }
    public Integer getFreeCastsMax() { return freeCastsMax; }
    public void setFreeCastsMax(Integer freeCastsMax) { this.freeCastsMax = freeCastsMax; }
    public Integer getFreeCastsRemaining() { return freeCastsRemaining; }
    public void setFreeCastsRemaining(Integer freeCastsRemaining) { this.freeCastsRemaining = freeCastsRemaining; }
    public String getResetOn() { return resetOn; }
    public void setResetOn(String resetOn) { this.resetOn = resetOn; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
