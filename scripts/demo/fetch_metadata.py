"""Fetch public Steam identity metadata, never ratings or current regional prices.

Run only when deliberately refreshing the committed metadata snapshot.
"""
import json
import time
import urllib.request
from pathlib import Path

root = Path(__file__).resolve().parents[2]
catalog = json.loads((root/'scripts/demo/catalog.json').read_text(encoding='utf-8'))
result = []
for appid, title, *_ in catalog:
    url = f'https://store.steampowered.com/api/appdetails?appids={appid}&l=english'
    with urllib.request.urlopen(url, timeout=30) as response:
        payload = json.load(response)[str(appid)]
    if not payload.get('success'):
        raise RuntimeError(f'Steam metadata unavailable: {appid}')
    data = payload['data']
    result.append(dict(appid=appid, title=data['name'], developers=data.get('developers', []),
                       publishers=data.get('publishers', []), releaseDate=data['release_date'],
                       platforms=data['platforms'], languages=data.get('supported_languages', ''),
                       genres=data.get('genres', []), categories=data.get('categories', []),
                       sourceUrl=f'https://store.steampowered.com/app/{appid}/',
                       coverUrl=data.get('header_image'), fetchedAt='2026-11-13'))
    print(f'{appid}: {data["name"]}', flush=True)
    time.sleep(0.3)
(root/'scripts/demo/steam-metadata.json').write_text(json.dumps(result, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
