-- Backfill damageTypeOptions for Chromatic Orb and tempHpRolls for False Life & Heroism

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'RANGED_SPELL',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[{"diceCount":3,"diceType":"D8","damageType":"ACID","damageTypeOptions":["ACID","COLD","FIRE","LIGHTNING","POISON","THUNDER"],"conditional":false,"cantripScaling":false,"upcastDicePerLevel":1}]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'tempHpRolls', '[]'::jsonb,
    'higherLevelsDescription', 'O dano aumenta em 1d8 para cada nível de espaço acima do 1º.'
)
WHERE slug IN ('chromatic-orb', 'chromatic-orb-2014', 'chromatic-orb-2024')
   OR LOWER(name_en) = 'chromatic orb';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'tempHpRolls', '[{"diceCount":2,"diceType":"D4","flatBonus":4,"addSpellcastingMod":false,"upcastDicePerLevel":0,"upcastFlatPerLevel":5}]'::jsonb,
    'higherLevelsDescription', 'Você ganha 5 Pontos de Vida Temporários adicionais para cada nível de espaço acima do 1º.'
)
WHERE slug IN ('false-life', 'false-life-2014', 'false-life-2024')
   OR LOWER(name_en) = 'false life';

UPDATE player_character.spells
SET mechanical_properties = jsonb_build_object(
    'attackType', 'NONE',
    'saveAbility', NULL,
    'saveEffect', 'NONE',
    'damageRolls', '[]'::jsonb,
    'healingRolls', '[]'::jsonb,
    'tempHpRolls', '[{"diceCount":0,"diceType":"D4","flatBonus":0,"addSpellcastingMod":true,"upcastDicePerLevel":0,"upcastFlatPerLevel":0}]'::jsonb,
    'higherLevelsDescription', 'Você pode escolher uma criatura adicional para cada nível de espaço acima do 1º.'
)
WHERE slug IN ('heroism', 'heroism-2014', 'heroism-2024')
   OR LOWER(name_en) = 'heroism';
