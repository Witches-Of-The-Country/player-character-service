-- Migration V34: Backfill Legacy SRD 2014/2024 Spell Mechanics & Status Effects
-- Fixes V33's unsuffixed slug mismatch (*-2014 / *-2024) and normalizes any legacy numeric diceType entries.

-- 1. Normalize any legacy numeric diceType values (e.g., 8 -> "D8") in existing mechanical_properties
UPDATE player_character.spells
SET mechanical_properties = jsonb_set(
    mechanical_properties,
    '{damageRolls}',
    (
        SELECT COALESCE(
            jsonb_agg(
                CASE
                    WHEN jsonb_typeof(elem->'diceType') = 'number'
                        THEN jsonb_set(elem, '{diceType}', to_jsonb('D' || (elem->>'diceType')))
                    ELSE elem
                END
            ),
            '[]'::jsonb
        )
        FROM jsonb_array_elements(mechanical_properties->'damageRolls') AS elem
    )
)
WHERE mechanical_properties ? 'damageRolls'
  AND jsonb_typeof(mechanical_properties->'damageRolls') = 'array'
  AND EXISTS (
      SELECT 1
      FROM jsonb_array_elements(mechanical_properties->'damageRolls') AS elem
      WHERE jsonb_typeof(elem->'diceType') = 'number'
  );

-- 2. Backfill Cantrips (Level 0)
UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'RANGED_SPELL',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":1,"diceType":"D10","damageType":"FIRE","conditional":false,"cantripScaling":true,"upcastDicePerLevel":0}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', NULL
)
WHERE slug IN ('fire-bolt', 'fire-bolt-2014', 'fire-bolt-2024') OR LOWER(name_en) = 'fire bolt';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'DEX',
    'saveEffect', 'NEGATES',
    'damageRolls', '[{"diceCount":1,"diceType":"D8","damageType":"RADIANT","conditional":false,"cantripScaling":true,"upcastDicePerLevel":0}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', NULL
)
WHERE slug IN ('sacred-flame', 'sacred-flame-2014', 'sacred-flame-2024') OR LOWER(name_en) = 'sacred flame';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'RANGED_SPELL',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":1,"diceType":"D10","damageType":"FORCE","conditional":false,"cantripScaling":true,"upcastDicePerLevel":0}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', NULL
)
WHERE slug IN ('eldritch-blast', 'eldritch-blast-2014', 'eldritch-blast-2024') OR LOWER(name_en) = 'eldritch blast';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'RANGED_SPELL',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":1,"diceType":"D8","damageType":"COLD","conditional":false,"cantripScaling":true,"upcastDicePerLevel":0}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', NULL
)
WHERE slug IN ('ray-of-frost', 'ray-of-frost-2014', 'ray-of-frost-2024') OR LOWER(name_en) = 'ray of frost';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'MELEE_SPELL',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":1,"diceType":"D8","damageType":"LIGHTNING","conditional":false,"cantripScaling":true,"upcastDicePerLevel":0}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', NULL
)
WHERE slug IN ('shocking-grasp', 'shocking-grasp-2014', 'shocking-grasp-2024') OR LOWER(name_en) = 'shocking grasp';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'DEX',
    'saveEffect', 'NEGATES',
    'damageRolls', '[{"diceCount":1,"diceType":"D6","damageType":"ACID","conditional":false,"cantripScaling":true,"upcastDicePerLevel":0}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', NULL
)
WHERE slug IN ('acid-splash', 'acid-splash-2014', 'acid-splash-2024') OR LOWER(name_en) = 'acid splash';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'WIS',
    'saveEffect', 'NEGATES',
    'damageRolls', '[{"diceCount":1,"diceType":"D4","damageType":"PSYCHIC","conditional":false,"cantripScaling":true,"upcastDicePerLevel":0}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', NULL
)
WHERE slug IN ('vicious-mockery', 'vicious-mockery-2014', 'vicious-mockery-2024') OR LOWER(name_en) = 'vicious mockery';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', CASE WHEN ruleset = 'SRD_2024' THEN 'MELEE_SPELL' ELSE 'RANGED_SPELL' END,
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', CASE
        WHEN ruleset = 'SRD_2024' THEN '[{"diceCount":1,"diceType":"D10","damageType":"NECROTIC","conditional":false,"cantripScaling":true,"upcastDicePerLevel":0}]'::jsonb
        ELSE '[{"diceCount":1,"diceType":"D8","damageType":"NECROTIC","conditional":false,"cantripScaling":true,"upcastDicePerLevel":0}]'::jsonb
    END,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', NULL
)
WHERE slug IN ('chill-touch', 'chill-touch-2014', 'chill-touch-2024') OR LOWER(name_en) = 'chill touch';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', CASE WHEN ruleset = 'SRD_2024' THEN 'RANGED_SPELL' ELSE 'NONE' END,
    'saveAbility', CASE WHEN ruleset = 'SRD_2024' THEN NULL ELSE 'CON' END,
    'saveEffect', CASE WHEN ruleset = 'SRD_2024' THEN 'NONE' ELSE 'NEGATES' END,
    'damageRolls', '[{"diceCount":1,"diceType":"D12","damageType":"POISON","conditional":false,"cantripScaling":true,"upcastDicePerLevel":0}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', NULL
)
WHERE slug IN ('poison-spray', 'poison-spray-2014', 'poison-spray-2024') OR LOWER(name_en) = 'poison spray';

-- 3. Backfill Leveled Damage Spells
UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":3,"diceType":"D4","damageType":"FORCE","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'Cria 1 dardo adicional (1d4 + 1 de dano de energia) para cada nível de espaço acima do 1º.'
)
WHERE slug IN ('magic-missile', 'magic-missile-2014', 'magic-missile-2024') OR LOWER(name_en) = 'magic missile';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'DEX',
    'saveEffect', 'HALF',
    'damageRolls', '[{"diceCount":3,"diceType":"D6","damageType":"FIRE","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 1d6 para cada nível de espaço acima do 1º.'
)
WHERE slug IN ('burning-hands', 'burning-hands-2014', 'burning-hands-2024') OR LOWER(name_en) = 'burning hands';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'RANGED_SPELL',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":4,"diceType":"D6","damageType":"RADIANT","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 1d6 para cada nível de espaço acima do 1º.'
)
WHERE slug IN ('guiding-bolt', 'guiding-bolt-2014', 'guiding-bolt-2024') OR LOWER(name_en) = 'guiding bolt';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', CASE WHEN ruleset = 'SRD_2024' THEN 'NONE' ELSE 'MELEE_SPELL' END,
    'saveAbility', CASE WHEN ruleset = 'SRD_2024' THEN 'CON' ELSE NULL END,
    'saveEffect', CASE WHEN ruleset = 'SRD_2024' THEN 'HALF' ELSE 'NONE' END,
    'damageRolls', CASE
        WHEN ruleset = 'SRD_2024' THEN '[{"diceCount":2,"diceType":"D10","damageType":"NECROTIC","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb
        ELSE '[{"diceCount":3,"diceType":"D10","damageType":"NECROTIC","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb
    END,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 1d10 para cada nível de espaço acima do 1º.'
)
WHERE slug IN ('inflict-wounds', 'inflict-wounds-2014', 'inflict-wounds-2024') OR LOWER(name_en) = 'inflict wounds';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'RANGED_SPELL',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":3,"diceType":"D8","damageType":"ACID","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 1d8 para cada nível de espaço acima do 1º.'
)
WHERE slug IN ('chromatic-orb', 'chromatic-orb-2014', 'chromatic-orb-2024') OR LOWER(name_en) = 'chromatic orb';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'RANGED_SPELL',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":6,"diceType":"D6","damageType":"FIRE","conditional":false,"cantripScaling":false,"upcastDicePerLevel":2}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'Cria 1 raio adicional (2d6 de dano de fogo) para cada nível de espaço acima do 2º.'
)
WHERE slug IN ('scorching-ray', 'scorching-ray-2014', 'scorching-ray-2024') OR LOWER(name_en) = 'scorching ray';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'CON',
    'saveEffect', 'HALF',
    'damageRolls', '[{"diceCount":3,"diceType":"D8","damageType":"THUNDER","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 1d8 para cada nível de espaço acima do 2º.'
)
WHERE slug IN ('shatter', 'shatter-2014', 'shatter-2024') OR LOWER(name_en) = 'shatter';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'MELEE_SPELL',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":1,"diceType":"D8","damageType":"FORCE","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 1d8 (2024) ou 1d8 a cada 2 níveis (2014) acima do 2º.'
)
WHERE slug IN ('spiritual-weapon', 'spiritual-weapon-2014', 'spiritual-weapon-2024') OR LOWER(name_en) = 'spiritual weapon';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'DEX',
    'saveEffect', 'HALF',
    'damageRolls', '[{"diceCount":8,"diceType":"D6","damageType":"FIRE","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 1d6 para cada nível de espaço acima do 3º.'
)
WHERE slug IN ('fireball', 'fireball-2014', 'fireball-2024') OR LOWER(name_en) = 'fireball';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'DEX',
    'saveEffect', 'HALF',
    'damageRolls', '[{"diceCount":8,"diceType":"D6","damageType":"LIGHTNING","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 1d6 para cada nível de espaço acima do 3º.'
)
WHERE slug IN ('lightning-bolt', 'lightning-bolt-2014', 'lightning-bolt-2024') OR LOWER(name_en) = 'lightning bolt';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'CON',
    'saveEffect', 'HALF',
    'damageRolls', '[{"diceCount":8,"diceType":"D8","damageType":"COLD","conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 1d8 para cada nível de espaço acima do 5º.'
)
WHERE slug IN ('cone-of-cold', 'cone-of-cold-2014', 'cone-of-cold-2024') OR LOWER(name_en) = 'cone of cold';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'DEX',
    'saveEffect', 'HALF',
    'damageRolls', '[{"diceCount":10,"diceType":"D8","damageType":"LIGHTNING","conditional":false,"cantripScaling":false,"upcastDicePerLevel":0}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'Um raio adicional salta do alvo primário para cada nível de espaço acima do 6º.'
)
WHERE slug IN ('chain-lightning', 'chain-lightning-2014', 'chain-lightning-2024') OR LOWER(name_en) = 'chain lightning';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'DEX',
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":10,"diceType":"D6","damageType":"FORCE","conditional":false,"cantripScaling":false,"upcastDicePerLevel":3}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 3d6 para cada nível de espaço acima do 6º.'
)
WHERE slug IN ('disintegrate', 'disintegrate-2014', 'disintegrate-2024') OR LOWER(name_en) = 'disintegrate';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', 'CON',
    'saveEffect', 'HALF',
    'damageRolls', '[{"diceCount":7,"diceType":"D8","damageType":"NECROTIC","conditional":false,"cantripScaling":false,"upcastDicePerLevel":0}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'higherLevelsDescription', NULL
)
WHERE slug IN ('finger-of-death', 'finger-of-death-2014', 'finger-of-death-2024') OR LOWER(name_en) = 'finger of death';

-- 4. Backfill Healing Spells (2014 vs 2024 values)
UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[]'::jsonb,
    'healingRolls', CASE
        WHEN ruleset = 'SRD_2024' THEN '[{"diceCount":2,"diceType":"D8","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":2}]'::jsonb
        ELSE '[{"diceCount":1,"diceType":"D8","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":1}]'::jsonb
    END,
    'higherLevelsDescription', CASE
        WHEN ruleset = 'SRD_2024' THEN 'A cura aumenta em 2d8 para cada nível de espaço acima do 1º.'
        ELSE 'A cura aumenta em 1d8 para cada nível de espaço acima do 1º.'
    END
)
WHERE slug IN ('cure-wounds', 'cure-wounds-2014', 'cure-wounds-2024') OR LOWER(name_en) = 'cure wounds';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[]'::jsonb,
    'healingRolls', CASE
        WHEN ruleset = 'SRD_2024' THEN '[{"diceCount":2,"diceType":"D4","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":2}]'::jsonb
        ELSE '[{"diceCount":1,"diceType":"D4","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":1}]'::jsonb
    END,
    'higherLevelsDescription', CASE
        WHEN ruleset = 'SRD_2024' THEN 'A cura aumenta em 2d4 para cada nível de espaço acima do 1º.'
        ELSE 'A cura aumenta em 1d4 para cada nível de espaço acima do 1º.'
    END
)
WHERE slug IN ('healing-word', 'healing-word-2014', 'healing-word-2024') OR LOWER(name_en) = 'healing word';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[]'::jsonb,
    'healingRolls', CASE
        WHEN ruleset = 'SRD_2024' THEN '[{"diceCount":2,"diceType":"D4","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":1}]'::jsonb
        ELSE '[{"diceCount":1,"diceType":"D4","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":1}]'::jsonb
    END,
    'higherLevelsDescription', 'A cura aumenta em 1d4 para cada nível de espaço acima do 3º.'
)
WHERE slug IN ('mass-healing-word', 'mass-healing-word-2014', 'mass-healing-word-2024') OR LOWER(name_en) = 'mass healing word';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[]'::jsonb,
    'healingRolls', CASE
        WHEN ruleset = 'SRD_2024' THEN '[{"diceCount":5,"diceType":"D8","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":1}]'::jsonb
        ELSE '[{"diceCount":3,"diceType":"D8","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":1}]'::jsonb
    END,
    'higherLevelsDescription', 'A cura aumenta em 1d8 para cada nível de espaço acima do 5º.'
)
WHERE slug IN ('mass-cure-wounds', 'mass-cure-wounds-2014', 'mass-cure-wounds-2024') OR LOWER(name_en) = 'mass cure wounds';

-- 5. Backfill Spell <-> Status Effects for SRD 2014 & SRD 2024
INSERT INTO player_character.spell_status_effects (spell_id, status_effect_id, trigger_type, save_ability, duration_rounds, repeat_save_end_of_turn)
SELECT s.id, se.id, 'ON_FAILED_SAVE', 'WIS', 10, TRUE
FROM player_character.spells s
JOIN player_character.status_effects se ON se.ruleset = s.ruleset AND se.slug = 'paralyzed'
WHERE s.slug IN ('hold-person', 'hold-person-2014', 'hold-person-2024', 'hold-monster', 'hold-monster-2014', 'hold-monster-2024')
   OR LOWER(s.name_en) IN ('hold person', 'hold monster')
ON CONFLICT (spell_id, status_effect_id) DO NOTHING;

INSERT INTO player_character.spell_status_effects (spell_id, status_effect_id, trigger_type, save_ability, duration_rounds, repeat_save_end_of_turn)
SELECT s.id, se.id, 'ON_FAILED_SAVE', 'CON', 10, TRUE
FROM player_character.spells s
JOIN player_character.status_effects se ON se.ruleset = s.ruleset AND se.slug IN ('blinded', 'deafened')
WHERE s.slug IN ('blindness-deafness', 'blindness-deafness-2014', 'blindness-deafness-2024')
   OR LOWER(s.name_en) = 'blindness/deafness'
ON CONFLICT (spell_id, status_effect_id) DO NOTHING;

INSERT INTO player_character.spell_status_effects (spell_id, status_effect_id, trigger_type, save_ability, duration_rounds, repeat_save_end_of_turn)
SELECT s.id, se.id, 'ON_FAILED_SAVE', 'WIS', 600, FALSE
FROM player_character.spells s
JOIN player_character.status_effects se ON se.ruleset = s.ruleset AND se.slug = 'charmed'
WHERE s.slug IN ('charm-person', 'charm-person-2014', 'charm-person-2024')
   OR LOWER(s.name_en) = 'charm person'
ON CONFLICT (spell_id, status_effect_id) DO NOTHING;

INSERT INTO player_character.spell_status_effects (spell_id, status_effect_id, trigger_type, save_ability, duration_rounds, repeat_save_end_of_turn)
SELECT s.id, se.id, 'ON_FAILED_SAVE', 'STR', 10, FALSE
FROM player_character.spells s
JOIN player_character.status_effects se ON se.ruleset = s.ruleset AND se.slug = 'restrained'
WHERE s.slug IN ('entangle', 'entangle-2014', 'entangle-2024')
   OR LOWER(s.name_en) = 'entangle'
ON CONFLICT (spell_id, status_effect_id) DO NOTHING;

INSERT INTO player_character.spell_status_effects (spell_id, status_effect_id, trigger_type, save_ability, duration_rounds, repeat_save_end_of_turn)
SELECT s.id, se.id, 'ON_FAILED_SAVE', 'DEX', 600, FALSE
FROM player_character.spells s
JOIN player_character.status_effects se ON se.ruleset = s.ruleset AND se.slug = 'restrained'
WHERE s.slug IN ('web', 'web-2014', 'web-2024')
   OR LOWER(s.name_en) = 'web'
ON CONFLICT (spell_id, status_effect_id) DO NOTHING;

INSERT INTO player_character.spell_status_effects (spell_id, status_effect_id, trigger_type, save_ability, duration_rounds, repeat_save_end_of_turn)
SELECT s.id, se.id, 'ON_FAILED_SAVE', 'WIS', 10, TRUE
FROM player_character.spells s
JOIN player_character.status_effects se ON se.ruleset = s.ruleset AND se.slug = 'frightened'
WHERE s.slug IN ('fear', 'fear-2014', 'fear-2024')
   OR LOWER(s.name_en) = 'fear'
ON CONFLICT (spell_id, status_effect_id) DO NOTHING;

INSERT INTO player_character.spell_status_effects (spell_id, status_effect_id, trigger_type, save_ability, duration_rounds, repeat_save_end_of_turn)
SELECT s.id, se.id, 'ON_FAILED_SAVE', 'WIS', 10, FALSE
FROM player_character.spells s
JOIN player_character.status_effects se ON se.ruleset = s.ruleset AND se.slug IN ('charmed', 'incapacitated')
WHERE s.slug IN ('hypnotic-pattern', 'hypnotic-pattern-2014', 'hypnotic-pattern-2024')
   OR LOWER(s.name_en) = 'hypnotic pattern'
ON CONFLICT (spell_id, status_effect_id) DO NOTHING;

INSERT INTO player_character.spell_status_effects (spell_id, status_effect_id, trigger_type, save_ability, duration_rounds, repeat_save_end_of_turn)
SELECT s.id, se.id, 'AUTOMATIC', NULL, 10, FALSE
FROM player_character.spells s
JOIN player_character.status_effects se ON se.ruleset = s.ruleset AND se.slug = 'unconscious'
WHERE s.slug IN ('sleep', 'sleep-2014', 'sleep-2024')
   OR LOWER(s.name_en) = 'sleep'
ON CONFLICT (spell_id, status_effect_id) DO NOTHING;

INSERT INTO player_character.spell_status_effects (spell_id, status_effect_id, trigger_type, save_ability, duration_rounds, repeat_save_end_of_turn)
SELECT s.id, se.id, 'ON_FAILED_SAVE', 'CON', 10, FALSE
FROM player_character.spells s
JOIN player_character.status_effects se ON se.ruleset = s.ruleset AND se.slug = 'poisoned'
WHERE s.slug IN ('stinking-cloud', 'stinking-cloud-2014', 'stinking-cloud-2024', 'contagion', 'contagion-2014', 'contagion-2024')
   OR LOWER(s.name_en) IN ('stinking cloud', 'contagion')
ON CONFLICT (spell_id, status_effect_id) DO NOTHING;
