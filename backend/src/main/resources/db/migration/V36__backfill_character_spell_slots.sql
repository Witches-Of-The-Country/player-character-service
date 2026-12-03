-- Migration V36: Clean invalid/stale non-override character_spell_slots rows and clamp slots_used <= slots_max.
-- Also ensures Eldritch Knight / Arcane Trickster subclasses have THIRD spellcasting metadata regardless of ruleset suffix.

-- 1. Backfill Third-Caster Subclasses (including -2014 / -2024 suffixed slugs)
UPDATE player_character.subclasses
SET spellcasting_type = 'THIRD',
    spellcasting_ability = 'INT',
    spell_preparation_type = 'KNOWN'
WHERE (slug IN ('eldritch-knight', 'eldritch-knight-2014', 'eldritch-knight-2024', 'arcane-trickster', 'arcane-trickster-2014', 'arcane-trickster-2024')
       OR LOWER(name_en) IN ('eldritch knight', 'arcane trickster'))
  AND (spellcasting_type IS NULL OR spellcasting_type = 'NONE');

-- 2. Remove stale non-override rows with slots_max <= 0
DELETE FROM player_character.character_spell_slots
WHERE is_manual_override = FALSE
  AND slots_max <= 0;

-- 3. Remove stale non-override PACT rows on characters that have no PACT-casting class
DELETE FROM player_character.character_spell_slots css
WHERE css.is_manual_override = FALSE
  AND css.slot_type = 'PACT'
  AND NOT EXISTS (
      SELECT 1
      FROM player_character.class_progressions cp
      JOIN player_character.archetypes a ON a.id = cp.archetype_id
      LEFT JOIN player_character.subclasses sc ON sc.id = cp.subclass_id
      WHERE cp.character_id = css.character_id
        AND COALESCE(NULLIF(sc.spellcasting_type, 'NONE'), a.spellcasting_type) = 'PACT'
  );

-- 4. Clamp slots_used <= slots_max across all character_spell_slots rows
UPDATE player_character.character_spell_slots
SET slots_used = slots_max
WHERE slots_used > slots_max;
