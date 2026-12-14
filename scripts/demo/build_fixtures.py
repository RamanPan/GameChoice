"""Rebuild demo SQL/requests: real identities, explicitly educational numbers.

Steam metadata is a committed public snapshot. catalog.json contains synthetic
examples, NOT official Steam/Metacritic/HLTB measurements. No network at runtime.
"""
import copy
import json
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
catalog = json.loads((ROOT/'scripts/demo/catalog.json').read_text(encoding='utf-8'))
metadata = {m['appid']: m for m in json.loads((ROOT/'scripts/demo/steam-metadata.json').read_text(encoding='utf-8'))}

def quote(value):
    return 'NULL' if value is None else "'" + str(value).replace("'", "''") + "'"

genres = {int(g['id']): g['description'] for m in metadata.values() for g in m['genres']}
sql = ['--liquibase formatted sql', '--changeset gameselector:007-demo-catalog',
       '-- Existing games; educational numerical values, not official ratings or prices.']
for genre_id, name in sorted(genres.items()):
    sql.append(f'INSERT INTO genres(id,name) VALUES ({900100+genre_id},{quote(name)});')
games = []
for n, (appid, title, price, player, critic, hours, difficulty, disk) in enumerate(catalog, 1):
    m = metadata[appid]
    year = int(re.search(r'\b(19|20)\d{2}\b', m['releaseDate']['date'])[0])
    genre_ids = {int(g['id']) for g in m['genres']}
    description = 'Существующая игра. Числовые показатели, возраст и требования ПК — демонстрационные данные, не официальные сведения.'
    if critic is None:
        description += ' Оценка критиков намеренно отсутствует для проверки исключения.'
    g = dict(id=900000+n, title=title, price=price, player=player, critic=critic,
             hours=hours, difficulty=difficulty, year=year, disk=disk, genres={genres[i] for i in genre_ids})
    games.append(g)
    columns = ['id','title','description','developer','publisher','release_year','price_rub','player_rating',
               'critic_rating','critic_rating_source','critic_rating_updated_at','main_story_hours','difficulty','disk_gb',
               'min_system_requirements','age_rating','source_url','cover_url','data_source','data_updated_at','is_demo']
    values = [str(g['id']),quote(title),quote(description),quote(', '.join(m['developers'])),
              quote(', '.join(m['publishers'])),str(year),str(price),str(player),str(critic) if critic is not None else 'NULL',
              quote('демонстрационные данные' if critic is not None else None),
              quote('2026-11-13T00:00:00Z' if critic is not None else None),str(hours),str(difficulty),str(disk),
              quote('Учебный профиль: CPU 2 GHz, RAM 4 GB. Для реальных требований см. источник.'),quote('12+'),
              quote(m['sourceUrl']),quote(m['coverUrl']),quote('демонстрационные данные'),quote('2026-11-13T00:00:00Z'),'true']
    sql.append(f"INSERT INTO games({','.join(columns)})\nVALUES ({','.join(values)});")
    for genre_id in sorted(genre_ids):
        sql.append(f"INSERT INTO game_genres VALUES ({g['id']},{900100+genre_id});")
    for platform, supported in m['platforms'].items():
        if supported:
            sql.append(f"INSERT INTO game_platforms VALUES ({g['id']},{quote({'windows':'WINDOWS','mac':'MACOS','linux':'LINUX'}[platform])});")
    for language in ['en'] + (['ru'] if 'Russian' in m['languages'] else []):
        sql.append(f"INSERT INTO game_languages VALUES ({g['id']},{quote(language)});")
    modes = {1:'MULTIPLAYER',2:'SINGLE_PLAYER',9:'COOPERATIVE'}
    for category in m['categories']:
        if category['id'] in modes:
            sql.append(f"INSERT INTO game_modes VALUES ({g['id']},{quote(modes[category['id']])});")
sql += ["SELECT setval(pg_get_serial_sequence('games','id'),(SELECT max(id) FROM games));",
        "SELECT setval(pg_get_serial_sequence('genres','id'),(SELECT max(id) FROM genres));"]
(ROOT/'src/main/resources/db/changelog/changes/007-demo-catalog.sql').write_text('\n'.join(sql)+'\n', encoding='utf-8')

# Include the extra genre links from 010 in engine requests without changing seed 007.
taxonomy = (ROOT/'src/main/resources/db/changelog/changes/010-demo-taxonomy.sql').read_text(encoding='utf-8')
by_id = {game['id']: game for game in games}
for game_id, name in re.findall(r"\((\d+), '([^']+)', '", taxonomy.split(') AS addition(game_id,name,label)')[0]):
    by_id[int(game_id)]['genres'].add(name)

# On a fresh database PostgreSQL assigns the next IDs in seed order.
series = json.loads((ROOT/'scripts/demo/series.json').read_text(encoding='utf-8'))
rows = []
for position, g in enumerate(series, 1):
    source = f"https://store.steampowered.com/app/{g['appid']}/"
    fields = [str(position), quote(source)]
    fields += [quote(g[key]) for key in ('title', 'description', 'developer', 'publisher', 'cover')]
    fields += [str(g[key]) for key in ('year', 'price', 'player', 'critic', 'hours', 'difficulty', 'disk')]
    fields.append(quote(g['age']))
    fields += [quote('|'.join(g[key])) for key in ('genres', 'platforms', 'languages', 'modes')]
    rows.append('    (' + ', '.join(fields) + ')')
    games.append(dict(g, id=900001 + len(games), genres=set(g['genres'])))

template = (ROOT/'scripts/demo/series.sql.in').read_text(encoding='utf-8')
(ROOT/'src/main/resources/db/changelog/changes/011-demo-series.sql').write_text(
    template.replace('-- SERIES_ROWS', ',\n'.join(rows)), encoding='utf-8')

# GTA VI is seeded separately in 012 because it has no Steam app ID.
games.append(dict(id=900051, price=5990, player=94, critic=96, hours=45,
                  difficulty=3, year=2026, disk=150, genres={'Action', 'Adventure', 'Open World'}))
preferred = {25}
preferred_names = {genres[i] for i in preferred}

def genre_match(game):
    return 100 * len(game['genres'] & preferred_names) / len(game['genres'])

base = json.loads((ROOT/'python/examples/selection_request.json').read_text(encoding='utf-8'))
base['excludedCount'] = 1
base['candidates'] = [dict(gameId=g['id'], values=dict(zip(
    ['PRICE_RUB','PLAYER_RATING','CRITIC_RATING','MAIN_STORY_HOURS','GENRE_MATCH','DIFFICULTY','RELEASE_YEAR','DISK_GB'],
    [g['price'],g['player'],g['critic'],g['hours'],genre_match(g),g['difficulty'],g['year'],g['disk']])))
    for g in games if g['critic'] is not None]
base['criterionGoals'][3].update(min=20, max=60, scale=40)
base['criterionGoals'][4]['target'] = 100
base['criterionGoals'][6]['target'] = 2020
base['criterionGoals'][7].update(target=50, scale=50)
for name, weight in [('balanced', 1), ('budget', 5)]:
    request = copy.deepcopy(base)
    request['criterionGoals'][0]['weight'] = weight
    destination = ROOT/'python/examples/demo'
    (destination/f'{name}-engine.json').write_text(json.dumps(request, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
    criteria = [{k: v for k, v in goal.items() if k != 'scale'} | {'enabled': True}
                for goal in request['criterionGoals']]
    scenario = dict(name=f'Demo {name}', criteria=criteria, preferredGenreIds=[900100+i for i in sorted(preferred)], filters={})
    (destination/f'{name}-scenario.json').write_text(json.dumps(scenario, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
print(f"Generated {len(games)} games, {len(base['candidates'])} complete candidates, 2 engine + 2 API fixtures")
