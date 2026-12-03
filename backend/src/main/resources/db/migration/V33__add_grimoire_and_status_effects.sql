-- Migration V33: Add Grimoire (character_spells, character_spell_slots, spell_classes)
-- and Status Effects (status_effects, spell_status_effects, character_status_effects)

-- 1. Status Effects Catalog
CREATE TABLE IF NOT EXISTS player_character.status_effects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ruleset VARCHAR(20) NOT NULL DEFAULT 'SRD_2014',
    slug VARCHAR(120) NOT NULL,
    name_en VARCHAR(120) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    skips_turn BOOLEAN NOT NULL DEFAULT FALSE,
    blocks_actions BOOLEAN NOT NULL DEFAULT FALSE,
    blocks_reactions BOOLEAN NOT NULL DEFAULT FALSE,
    blocks_movement BOOLEAN NOT NULL DEFAULT FALSE,
    breaks_concentration BOOLEAN NOT NULL DEFAULT FALSE,
    modifiers JSONB NOT NULL DEFAULT '{}'::jsonb,
    source VARCHAR(20) NOT NULL DEFAULT 'SRD',
    owner_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (ruleset, slug)
);

CREATE INDEX IF NOT EXISTS idx_status_effects_ruleset_owner
    ON player_character.status_effects (ruleset, owner_id);

-- 2. Spell <-> Status Effect Join Table
CREATE TABLE IF NOT EXISTS player_character.spell_status_effects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    spell_id UUID NOT NULL REFERENCES player_character.spells(id) ON DELETE CASCADE,
    status_effect_id UUID NOT NULL REFERENCES player_character.status_effects(id) ON DELETE CASCADE,
    trigger_type VARCHAR(30) NOT NULL DEFAULT 'ON_FAILED_SAVE',
    save_ability VARCHAR(10),
    duration_rounds INT,
    repeat_save_end_of_turn BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (spell_id, status_effect_id)
);

CREATE INDEX IF NOT EXISTS idx_spell_status_effects_spell_id
    ON player_character.spell_status_effects (spell_id);

-- 3. Spell <-> Class (Archetype) Join Table
CREATE TABLE IF NOT EXISTS player_character.spell_classes (
    spell_id UUID NOT NULL REFERENCES player_character.spells(id) ON DELETE CASCADE,
    archetype_id UUID NOT NULL REFERENCES player_character.archetypes(id) ON DELETE CASCADE,
    PRIMARY KEY (spell_id, archetype_id)
);

CREATE INDEX IF NOT EXISTS idx_spell_classes_archetype_id
    ON player_character.spell_classes (archetype_id);

-- 4. Character Spells (Grimoire)
CREATE TABLE IF NOT EXISTS player_character.character_spells (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    character_id UUID NOT NULL REFERENCES player_character.characters(id) ON DELETE CASCADE,
    spell_id UUID NOT NULL REFERENCES player_character.spells(id) ON DELETE CASCADE,
    source_type VARCHAR(30) NOT NULL DEFAULT 'CLASS',
    source_id UUID,
    casting_mode VARCHAR(30) NOT NULL DEFAULT 'PREPARED',
    spellcasting_ability VARCHAR(10),
    is_prepared BOOLEAN NOT NULL DEFAULT FALSE,
    free_casts_max INT,
    free_casts_remaining INT,
    reset_on VARCHAR(20),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (character_id, spell_id, source_type)
);

CREATE INDEX IF NOT EXISTS idx_character_spells_character_id
    ON player_character.character_spells (character_id);

-- 5. Character Spell Slots (Standard + Pact Magic)
CREATE TABLE IF NOT EXISTS player_character.character_spell_slots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    character_id UUID NOT NULL REFERENCES player_character.characters(id) ON DELETE CASCADE,
    slot_type VARCHAR(20) NOT NULL DEFAULT 'STANDARD',
    spell_level INT NOT NULL CHECK (spell_level BETWEEN 1 AND 9),
    slots_max INT NOT NULL DEFAULT 0 CHECK (slots_max >= 0),
    slots_used INT NOT NULL DEFAULT 0 CHECK (slots_used >= 0),
    is_manual_override BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (character_id, slot_type, spell_level)
);

CREATE INDEX IF NOT EXISTS idx_character_spell_slots_character_id
    ON player_character.character_spell_slots (character_id);

-- 6. Character Active Status Effects
CREATE TABLE IF NOT EXISTS player_character.character_status_effects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    character_id UUID NOT NULL REFERENCES player_character.characters(id) ON DELETE CASCADE,
    status_effect_id UUID NOT NULL REFERENCES player_character.status_effects(id) ON DELETE CASCADE,
    source_spell_id UUID REFERENCES player_character.spells(id) ON DELETE SET NULL,
    source_name VARCHAR(120),
    remaining_rounds INT CHECK (remaining_rounds IS NULL OR remaining_rounds >= 0),
    applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_character_status_effects_character_id
    ON player_character.character_status_effects (character_id);

-- 7. Character Concentration Tracking
ALTER TABLE player_character.characters
    ADD COLUMN IF NOT EXISTS concentrating_spell_id UUID REFERENCES player_character.spells(id) ON DELETE SET NULL;

-- 8. Subclass Spellcasting Overrides (Third-Casters: Eldritch Knight, Arcane Trickster)
ALTER TABLE player_character.subclasses
    ADD COLUMN IF NOT EXISTS spellcasting_type VARCHAR(20),
    ADD COLUMN IF NOT EXISTS spellcasting_ability VARCHAR(10),
    ADD COLUMN IF NOT EXISTS spell_preparation_type VARCHAR(20);

-- 9. Seed SRD 2014 & SRD 2024 Standard Conditions
INSERT INTO player_character.status_effects (
    ruleset, slug, name_en, name, description,
    skips_turn, blocks_actions, blocks_reactions, blocks_movement, breaks_concentration, modifiers, source
)
SELECT
    r.ruleset, c.slug, c.name_en, c.name, c.description,
    c.skips_turn, c.blocks_actions, c.blocks_reactions, c.blocks_movement, c.breaks_concentration, c.modifiers::jsonb, 'SRD'
FROM (VALUES ('SRD_2014'), ('SRD_2024')) AS r(ruleset)
CROSS JOIN (VALUES
    ('blinded', 'Blinded', 'Cego', 'Não pode ver e falha automaticamente em testes de habilidade que exijam visão. Ataques contra têm vantagem; ataques seus têm desvantagem.', FALSE, FALSE, FALSE, FALSE, FALSE, '{"attackRoll":"DISADVANTAGE","attacksAgainst":"ADVANTAGE"}'),
    ('charmed', 'Charmed', 'Enfeitiçado', 'Não pode atacar o encantador nem atingi-lo com habilidades ou efeitos mágicos nocivos.', FALSE, FALSE, FALSE, FALSE, FALSE, '{}'),
    ('deafened', 'Deafened', 'Surdo', 'Não pode ouvir e falha automaticamente em testes de habilidade que exijam audição.', FALSE, FALSE, FALSE, FALSE, FALSE, '{}'),
    ('frightened', 'Frightened', 'Amedrontado', 'Tem desvantagem em testes de habilidade e jogadas de ataque enquanto a fonte do medo estiver na linha de visão.', FALSE, FALSE, FALSE, FALSE, FALSE, '{"attackRoll":"DISADVANTAGE","abilityCheck":"DISADVANTAGE"}'),
    ('grappled', 'Grappled', 'Agarrado', 'O deslocamento se torna 0 e não pode se beneficiar de nenhum bônus no deslocamento.', FALSE, FALSE, FALSE, TRUE, FALSE, '{}'),
    ('incapacitated', 'Incapacitated', 'Incapacitado', 'Não pode realizar ações ou reações e perde a concentração.', FALSE, TRUE, TRUE, FALSE, TRUE, '{}'),
    ('invisible', 'Invisible', 'Invisível', 'Impossível de ser visto sem magia ou sentido especial. Ataques seus têm vantagem; ataques contra têm desvantagem.', FALSE, FALSE, FALSE, FALSE, FALSE, '{"attackRoll":"ADVANTAGE","attacksAgainst":"DISADVANTAGE"}'),
    ('paralyzed', 'Paralyzed', 'Paralisado', 'Incapacitado, não pode se mover ou falar. Falha automaticamente em salvaguardas de FOR e DES; ataques corpo a corpo são acertos críticos.', TRUE, TRUE, TRUE, TRUE, TRUE, '{"autoFailSaves":["STR","DEX"],"attacksAgainst":"ADVANTAGE"}'),
    ('petrified', 'Petrified', 'Petrificado', 'Transformado em substância sólida inanimada. Incapacitado, sem movimento, resistência a todos os danos.', TRUE, TRUE, TRUE, TRUE, TRUE, '{"autoFailSaves":["STR","DEX"],"attacksAgainst":"ADVANTAGE"}'),
    ('poisoned', 'Poisoned', 'Envenenado', 'Tem desvantagem em jogadas de ataque e testes de habilidade.', FALSE, FALSE, FALSE, FALSE, FALSE, '{"attackRoll":"DISADVANTAGE","abilityCheck":"DISADVANTAGE"}'),
    ('prone', 'Prone', 'Caído', 'Só pode rastejar ou gastar metade do deslocamento para levantar. Desvantagem em ataques.', FALSE, FALSE, FALSE, FALSE, FALSE, '{"attackRoll":"DISADVANTAGE"}'),
    ('restrained', 'Restrained', 'Impedido', 'Deslocamento 0. Desvantagem em jogadas de ataque e salvaguardas de DES; ataques contra têm vantagem.', FALSE, FALSE, FALSE, TRUE, FALSE, '{"attackRoll":"DISADVANTAGE","attacksAgainst":"ADVANTAGE"}'),
    ('stunned', 'Stunned', 'Atordoado', 'Incapacitado, não pode se mover e só fala de forma vacilante. Falha em salvaguardas de FOR e DES; ataques contra têm vantagem.', TRUE, TRUE, TRUE, TRUE, TRUE, '{"autoFailSaves":["STR","DEX"],"attacksAgainst":"ADVANTAGE"}'),
    ('unconscious', 'Unconscious', 'Inconsciente', 'Incapacitado, sem movimento ou fala, sem consciência do ambiente. Cai no chão, falha em FOR/DES e ataques corpo a corpo são críticos.', TRUE, TRUE, TRUE, TRUE, TRUE, '{"autoFailSaves":["STR","DEX"],"attacksAgainst":"ADVANTAGE"}'),
    ('exhaustion', 'Exhaustion', 'Exaustão', 'Níveis cumulativos de exaustão reduzem capacidades físicas e mágicas até a morte no nível 6.', FALSE, FALSE, FALSE, FALSE, FALSE, '{}')
) AS c(slug, name_en, name, description, skips_turn, blocks_actions, blocks_reactions, blocks_movement, breaks_concentration, modifiers)
ON CONFLICT (ruleset, slug) DO NOTHING;

-- 10. Backfill Archetype Spell Preparation Types
UPDATE player_character.archetypes
SET spell_preparation_type = 'PREPARED'
WHERE LOWER(name) IN ('cleric', 'druid', 'paladin', 'wizard')
  AND spell_preparation_type = 'NONE';

UPDATE player_character.archetypes
SET spell_preparation_type = CASE WHEN ruleset = 'SRD_2024' THEN 'PREPARED' ELSE 'KNOWN' END
WHERE LOWER(name) IN ('bard', 'ranger', 'sorcerer', 'warlock')
  AND spell_preparation_type = 'NONE';

-- Backfill Third-Caster Subclasses (if present)
UPDATE player_character.subclasses
SET spellcasting_type = 'THIRD',
    spellcasting_ability = 'INT',
    spell_preparation_type = 'KNOWN'
WHERE slug IN ('eldritch-knight', 'arcane-trickster')
  AND spellcasting_type IS NULL;

-- 11. Backfill Core SRD Spell Mechanics (Damage, Healing, Cantrip & Upcast Scaling)
UPDATE player_character.spells
SET mechanical_properties = jsonb_set(
    COALESCE(mechanical_properties, '{}'::jsonb),
    '{damageRolls}',
    '[{"diceCount":1,"diceType":"D10","damageType":"FIRE","conditional":false,"cantripScaling":true}]'::jsonb
)
WHERE slug = 'fire-bolt';

UPDATE player_character.spells
SET mechanical_properties = jsonb_set(
    COALESCE(mechanical_properties, '{}'::jsonb),
    '{damageRolls}',
    '[{"diceCount":1,"diceType":"D8","damageType":"RADIANT","conditional":false,"cantripScaling":true}]'::jsonb
)
WHERE slug = 'sacred-flame';

UPDATE player_character.spells
SET mechanical_properties = jsonb_set(
    COALESCE(mechanical_properties, '{}'::jsonb),
    '{damageRolls}',
    '[{"diceCount":1,"diceType":"D10","damageType":"FORCE","conditional":false,"cantripScaling":true}]'::jsonb
)
WHERE slug = 'eldritch-blast';

UPDATE player_character.spells
SET mechanical_properties = jsonb_set(
    COALESCE(mechanical_properties, '{}'::jsonb),
    '{damageRolls}',
    '[{"diceCount":8,"diceType":"D6","damageType":"FIRE","conditional":false,"upcastDicePerLevel":1}]'::jsonb
)
WHERE slug = 'fireball';

UPDATE player_character.spells
SET mechanical_properties = jsonb_set(
    COALESCE(mechanical_properties, '{}'::jsonb),
    '{healingRolls}',
    '[{"diceCount":1,"diceType":"D8","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":1}]'::jsonb
)
WHERE slug = 'cure-wounds';

UPDATE player_character.spells
SET mechanical_properties = jsonb_set(
    COALESCE(mechanical_properties, '{}'::jsonb),
    '{healingRolls}',
    '[{"diceCount":1,"diceType":"D4","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":1}]'::jsonb
)
WHERE slug = 'healing-word';

-- Link Hold Person -> Paralyzed
INSERT INTO player_character.spell_status_effects (spell_id, status_effect_id, trigger_type, save_ability, duration_rounds, repeat_save_end_of_turn)
SELECT s.id, se.id, 'ON_FAILED_SAVE', 'WIS', 10, TRUE
FROM player_character.spells s
JOIN player_character.status_effects se ON se.ruleset = s.ruleset AND se.slug = 'paralyzed'
WHERE s.slug = 'hold-person'
ON CONFLICT (spell_id, status_effect_id) DO NOTHING;
