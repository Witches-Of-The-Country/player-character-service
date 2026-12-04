package com.dungeoneer.playerCharacter.adapter.out.persistence;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "character_status_effects", schema = "player_character")
public class CharacterStatusEffectJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "character_id", nullable = false)
    private UUID characterId;

    @Column(name = "status_effect_id", nullable = false)
    private UUID statusEffectId;

    @Column(name = "source_spell_id")
    private UUID sourceSpellId;

    @Column(name = "source_name", length = 120)
    private String sourceName;

    @Column(name = "remaining_rounds")
    private Integer remainingRounds;

    @Column(name = "applied_at", nullable = false, updatable = false)
    private Instant appliedAt = Instant.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getCharacterId() { return characterId; }
    public void setCharacterId(UUID characterId) { this.characterId = characterId; }
    public UUID getStatusEffectId() { return statusEffectId; }
    public void setStatusEffectId(UUID statusEffectId) { this.statusEffectId = statusEffectId; }
    public UUID getSourceSpellId() { return sourceSpellId; }
    public void setSourceSpellId(UUID sourceSpellId) { this.sourceSpellId = sourceSpellId; }
    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    public Integer getRemainingRounds() { return remainingRounds; }
    public void setRemainingRounds(Integer remainingRounds) { this.remainingRounds = remainingRounds; }
    public Instant getAppliedAt() { return appliedAt; }
    public void setAppliedAt(Instant appliedAt) { this.appliedAt = appliedAt; }
}
