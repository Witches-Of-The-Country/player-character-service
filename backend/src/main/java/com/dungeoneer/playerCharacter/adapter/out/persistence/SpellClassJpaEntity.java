package com.dungeoneer.playerCharacter.adapter.out.persistence;

import jakarta.persistence.*;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "spell_classes", schema = "player_character")
@IdClass(SpellClassJpaEntity.SpellClassId.class)
public class SpellClassJpaEntity {

    @Id
    @Column(name = "spell_id", nullable = false)
    private UUID spellId;

    @Id
    @Column(name = "archetype_id", nullable = false)
    private UUID archetypeId;

    public SpellClassJpaEntity() {}

    public SpellClassJpaEntity(UUID spellId, UUID archetypeId) {
        this.spellId = spellId;
        this.archetypeId = archetypeId;
    }

    public UUID getSpellId() { return spellId; }
    public void setSpellId(UUID spellId) { this.spellId = spellId; }
    public UUID getArchetypeId() { return archetypeId; }
    public void setArchetypeId(UUID archetypeId) { this.archetypeId = archetypeId; }

    public static class SpellClassId implements Serializable {
        private UUID spellId;
        private UUID archetypeId;

        public SpellClassId() {}
        public SpellClassId(UUID spellId, UUID archetypeId) {
            this.spellId = spellId;
            this.archetypeId = archetypeId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof SpellClassId that)) return false;
            return Objects.equals(spellId, that.spellId) && Objects.equals(archetypeId, that.archetypeId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(spellId, archetypeId);
        }
    }
}
