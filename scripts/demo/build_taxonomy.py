"""Generate additive taxonomy migrations; never rewrite the original demo migration."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
taxonomy = json.loads((ROOT / 'scripts/demo/catalog-taxonomy.json').read_text(encoding='utf-8'))
catalog = json.loads((ROOT / 'scripts/demo/catalog.json').read_text(encoding='utf-8'))
target = ROOT / 'src/main/resources/db/changelog/changes'

def quote(value):
    return "'" + value.replace("'", "''") + "'"

genre_rows = ',\n'.join('    (' + quote(name) + ', ' + quote(label) + ')'
                         for name, label in taxonomy['genres'].items())
genre_sql = """--liquibase formatted sql
--changeset gameselector:009-expanded-genres
-- Preserve existing IDs and administrator-defined names, including Russian aliases.
INSERT INTO genres(name)
SELECT seed.name FROM (VALUES
""" + genre_rows + """
) AS seed(name,label)
WHERE NOT EXISTS (SELECT 1 FROM genres existing
    WHERE lower(existing.name) IN (lower(seed.name),lower(seed.label)));
"""
(target / '009-expanded-genres.sql').write_text(genre_sql, encoding='utf-8')

genres, platforms = [], []
for index, (appid, title, *_) in enumerate(catalog, 1):
    addition = taxonomy['games'][str(appid)]
    for genre in addition['genres']:
        genres.append(f"    ({900000 + index}, {quote(genre)}, {quote(taxonomy['genres'][genre])})")
    for platform in addition['platforms']:
        platforms.append(f"    ({900000 + index}, {quote(platform)})")
sql = """--liquibase formatted sql
--changeset gameselector:010-demo-taxonomy
-- Curated supplementary genres and console editions. Existing links and snapshots remain intact.
-- Only the original educational demo games are enriched; custom games are untouched.
INSERT INTO game_genres(game_id,genre_id)
SELECT game.id,genre.id FROM (VALUES
""" + ',\n'.join(genres) + """
) AS addition(game_id,name,label)
JOIN games game ON game.id=addition.game_id AND game.is_demo
JOIN genres genre ON lower(genre.name) IN (lower(addition.name),lower(addition.label))
ON CONFLICT DO NOTHING;

INSERT INTO game_platforms(game_id,platform_code)
SELECT game.id,addition.platform FROM (VALUES
""" + ',\n'.join(platforms) + """
) AS addition(game_id,platform)
JOIN games game ON game.id=addition.game_id AND game.is_demo
ON CONFLICT DO NOTHING;
"""
(target / '010-demo-taxonomy.sql').write_text(sql, encoding='utf-8')
print(f"Generated {len(taxonomy['genres'])} genres, {len(genres)} genre links, {len(platforms)} console links")
