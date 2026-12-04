-- V38: Add default_slot to items, introduce MISC non-equippable category, and migrate legacy items

ALTER TABLE player_character.items
    ADD COLUMN IF NOT EXISTS default_slot VARCHAR(32);

ALTER TABLE player_character.items
    DROP CONSTRAINT IF EXISTS chk_items_default_slot;

ALTER TABLE player_character.items
    ADD CONSTRAINT chk_items_default_slot CHECK (
        default_slot IS NULL OR default_slot IN (
            'CHEST', 'GLOVES', 'BOOTS', 'HELMET', 'PANTS',
            'LEFT_HAND', 'RIGHT_HAND', 'CLOAK',
            'RING_1', 'RING_2', 'NECKLACE', 'TRINKET'
        )
    );

-- Reclassify legacy non-wearable EQUIPMENT items (kits, tools, foci, adventuring gear) to MISC
UPDATE player_character.items
SET item_category = 'MISC',
    default_slot = NULL
WHERE item_category IN ('EQUIPMENT', 'ADVENTURING_GEAR')
  AND (
      slug LIKE 'backpack-%'
      OR slug LIKE 'bedroll-%'
      OR slug LIKE 'rations-%'
      OR slug LIKE 'waterskin-%'
      OR slug LIKE 'rope-%'
      OR slug LIKE 'torch-%'
      OR slug LIKE 'tinderbox-%'
      OR slug LIKE 'crowbar-%'
      OR slug LIKE 'thieves-tools-%'
      OR slug LIKE 'healers-kit-%'
      OR slug LIKE 'holy-symbol-%'
      OR slug LIKE 'arcane-focus-%'
      OR slug LIKE 'component-pouch-%'
      OR (
          (
              LOWER(item_type) IN (
                  'equipamento de aventura',
                  'ferramenta',
                  'foco de conjuração',
                  'foco de conjuracao',
                  'adventuring gear',
                  'tool',
                  'arcane focus',
                  'holy symbol'
              )
              OR LOWER(name) LIKE '%kit%'
              OR LOWER(name) LIKE '%foco arcano%'
              OR LOWER(name) LIKE '%mochila%'
          )
          AND LOWER(name) !~* '(bota|boot|luva|manopla|gauntlet|bracer|capacete|tiara|helm|diadema|headband|cal[çc]a|perneira|capa|manto|cloak|cape|colar|amuleto|medalh[ãa]o|amulet|necklace|periapt|anel|ring|cinto|cintur[ãa]o|faixa|belt|girdle|charm|talism[ãa]|talisman|trinket|berloque)'
      )
  );

-- Unequip any character_items pointing to MISC items
UPDATE player_character.character_items ci
SET is_equipped = FALSE,
    equipped_slot = NULL
FROM player_character.items i
WHERE ci.item_id = i.id
  AND i.item_category = 'MISC'
  AND (ci.is_equipped = TRUE OR ci.equipped_slot IS NOT NULL);

-- Merge any duplicate unequipped character_items stacks created by unequipping MISC items
WITH ranked AS (
    SELECT ci.id,
           ci.character_id,
           ci.item_id,
           ci.quantity,
           ci.is_attuned,
           ROW_NUMBER() OVER (PARTITION BY ci.character_id, ci.item_id ORDER BY ci.created_at ASC, ci.id ASC) AS rn,
           SUM(ci.quantity) OVER (PARTITION BY ci.character_id, ci.item_id) AS total_qty,
           BOOL_OR(ci.is_attuned) OVER (PARTITION BY ci.character_id, ci.item_id) AS any_attuned
    FROM player_character.character_items ci
    JOIN player_character.items i ON i.id = ci.item_id
    WHERE i.item_category = 'MISC'
      AND ci.is_equipped = FALSE
)
UPDATE player_character.character_items ci
SET quantity = r.total_qty,
    is_attuned = r.any_attuned
FROM ranked r
WHERE ci.id = r.id
  AND r.rn = 1
  AND r.total_qty > ci.quantity;

WITH duplicates AS (
    SELECT ci.id
    FROM (
        SELECT ci.id,
               ROW_NUMBER() OVER (PARTITION BY ci.character_id, ci.item_id ORDER BY ci.created_at ASC, ci.id ASC) AS rn
        FROM player_character.character_items ci
        JOIN player_character.items i ON i.id = ci.item_id
        WHERE i.item_category = 'MISC'
          AND ci.is_equipped = FALSE
    ) ci
    WHERE ci.rn > 1
)
DELETE FROM player_character.character_items ci
USING duplicates d
WHERE ci.id = d.id;
