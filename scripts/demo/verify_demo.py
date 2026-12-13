"""Run production CLI fixtures; optionally create scenarios and accept a live demo.

CLI: python3 scripts/demo/verify_demo.py
Live: set DEMO_USER_EMAIL/DEMO_USER_PASSWORD, then add --url http://localhost:8080
--smoke uses a new disposable USER and checks ownership, browser compare, admin edit.
Never prints passwords or tokens. Use a dedicated demo database.
"""
import argparse
import copy
import http.cookiejar
import json
import os
import re
import secrets
import subprocess
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
EXPECTED = {'balanced': 900031, 'budget': 900004}

def require(condition, message):
    if not condition:
        raise RuntimeError(message)

def fixture(name, kind):
    return json.loads((ROOT/f'python/examples/demo/{name}-{kind}.json').read_text(encoding='utf-8'))

def cli():
    results = {}
    for name, winner in EXPECTED.items():
        process = subprocess.run([sys.executable, str(ROOT/'python/selection_engine.py')],
                                 input=json.dumps(fixture(name, 'engine')).encode(), capture_output=True, timeout=5)
        require(process.returncode == 0, 'Production CLI failed')
        result = json.loads(process.stdout)
        require(result['selectedGameId'] == winner and len(result['ranking']) == 50, f'{name}: unexpected CLI ranking')
        results[name] = result
        print(f"CLI {name}: winner={winner}, top3={[r['gameId'] for r in result['ranking'][:3]]}")
    return results

def live(url, smoke, expected):
    def api(method, path, body=None, token=None, status=200):
        headers = {'Content-Type': 'application/json'}
        if token:
            headers['Authorization'] = 'Bearer ' + token
        request = urllib.request.Request(url+path, data=None if body is None else json.dumps(body).encode(), headers=headers, method=method)
        try:
            response = urllib.request.urlopen(request, timeout=20)
        except urllib.error.HTTPError as error:
            detail = json.loads(error.read())
            require(error.code == status, f"{method} {path}: HTTP {error.code}, expected {status}; fields={detail.get('fieldErrors', {})}")
            return None
        require(response.status == status, f'{method} {path}: HTTP {response.status}, expected {status}')
        content = response.read()
        return json.loads(content) if content else None

    email = f'release-{uuid.uuid4().hex}@example.test' if smoke else os.environ['DEMO_USER_EMAIL']
    user_password = secrets.token_urlsafe(24)+'aA1!' if smoke else os.environ['DEMO_USER_PASSWORD']
    api('POST', '/api/v1/auth/register', dict(email=email,password=user_password,displayName='Demo USER'), status=201)
    token = api('POST', '/api/v1/auth/login', dict(email=email,password=user_password))['accessToken']
    games = api('GET', '/api/v1/games?size=50', token=token)
    require(games['totalElements'] >= 51, 'Demo catalog has fewer than 51 games')
    cards = games['content'] + api('GET', '/api/v1/games?size=50&page=1', token=token)['content']
    require(all(g['is_demo'] and g['dataSource']=='демонстрационные данные' for g in cards if 900001 <= g['id'] <= 900051), 'Demo labels missing')
    results = {}
    for name, winner in EXPECTED.items():
        scenario = api('POST', '/api/v1/scenarios', fixture(name, 'scenario'), token, 201)
        result = api('POST', '/api/v1/selections', dict(scenarioId=scenario['id']), token, 201)
        require(result['selectedGameId'] == winner and len(result['ranking'])==len(expected[name]['ranking']), f'{name}: Java/Python result mismatch')
        require(result['excludedCount']==1 and result['reasonCounts']['MISSING_CRITIC_RATING']==1, 'Missing critic exclusion failed')
        for actual, reference in zip(result['ranking'], expected[name]['ranking']):
            require(all(actual[key]==reference[key] for key in ['gameId','maxDeviation','sumDeviation']), 'Full ranking differs from CLI')
        # Compare persisted GET with persisted GET: PostgreSQL timestamp precision
        # can round nanoseconds from the immediate POST response to microseconds.
        results[name] = api('GET', f"/api/v1/selections/{result['id']}", token=token)
        print(f"API {name}: winner={winner}, result=/selections/{result['id']}")
    history = api('GET','/api/v1/selections',token=token)
    require(history['totalElements']==2, 'Expected two history entries')
    # Real HTML cookie login + CSRF, compare three stored alternatives.
    browser = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
    page = browser.open(url+'/login').read().decode()
    csrf = re.search(r'name="_csrf"[^>]*value="([^"]+)"', page)
    require(csrf is not None, 'CSRF login field missing')
    browser.open(url+'/login', urllib.parse.urlencode(dict(email=email,password=user_password,_csrf=csrf[1])).encode()).read()
    result = results['balanced']
    ids = [row['gameId'] for row in result['ranking'][:3]]
    compare = browser.open(url+f"/selections/{result['id']}/compare?"+urllib.parse.urlencode([('gameIds', i) for i in ids])).read().decode()
    require(all(row['game']['title'] in compare for row in result['ranking'][:3]), 'Compare does not contain all three games')
    require(browser.open(url+'/selections').status==200, 'HTML history failed')
    try:
        browser.open(url+'/scenarios', urllib.parse.urlencode({'name':'No CSRF'}).encode())
        raise RuntimeError('CSRF-less POST accepted')
    except urllib.error.HTTPError as error:
        require(error.code==403, 'Expected CSRF 403')
    print('HTML login, compare 3, history, CSRF rejection: PASS')
    if smoke:
        foreign = f'release-{uuid.uuid4().hex}@example.test'
        api('POST','/api/v1/auth/register',dict(email=foreign,password=user_password,displayName='Foreign'),status=201)
        other = api('POST','/api/v1/auth/login',dict(email=foreign,password=user_password))['accessToken']
        api('GET',f"/api/v1/selections/{result['id']}",token=other,status=404)
        api('GET','/api/v1/admin/games/900005',token=token,status=403)
        api('GET','/api/v1/selections',status=401)
        # Controlled empty result from an impossible platform/language/mode intersection.
        empty = fixture('balanced','scenario')
        empty['filters'] = dict(allowedLanguages=['zu'])
        scenario = api('POST','/api/v1/scenarios',empty,token,201)
        no_games = api('POST','/api/v1/selections',dict(scenarioId=scenario['id']),token,201)
        require(no_games['status']=='NO_ALTERNATIVES' and not no_games['ranking'], 'No-games behavior failed')
        if os.environ.get('DEMO_ADMIN_EMAIL') and os.environ.get('DEMO_ADMIN_PASSWORD'):
            admin = api('POST','/api/v1/auth/login',dict(email=os.environ['DEMO_ADMIN_EMAIL'],password=os.environ['DEMO_ADMIN_PASSWORD']))['accessToken']
            game = api('GET','/api/v1/admin/games/900005',token=admin)
            fields = ['version','title','description','releaseYear','developer','publisher','coverUrl','sourceUrl','priceRub',
                      'playerRating','criticRating','criticRatingSource','criticRatingUpdatedAt','mainStoryHours','difficulty',
                      'diskGb','minSystemRequirements','platforms','languages','modes','ageRating','dataSource','dataUpdatedAt','is_demo']
            update = {key: game[key] for key in fields}
            update['genreIds'] = [g['id'] for g in game['genres']]
            update['description'] = (game['description'] or '')+' Release smoke.'
            changed = api('PUT','/api/v1/admin/games/900005',update,admin)
            require(changed['version']>game['version'], 'ADMIN edit did not increment version')
            frozen = api('GET',f"/api/v1/selections/{result['id']}",token=token)
            require(frozen==result, 'Historical snapshot changed after ADMIN edit')
            update['version']=changed['version']
            update['description']=game['description']
            api('PUT','/api/v1/admin/games/900005',update,admin)
            print('ADMIN bootstrap/login/edit/restore and frozen history: PASS')
        else:
            print('ADMIN live check: NOT RUN (set DEMO_ADMIN_EMAIL and DEMO_ADMIN_PASSWORD)')
        print('Ownership, role boundaries, JWT requirement, no games: PASS')

if __name__ == '__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--url')
    parser.add_argument('--smoke',action='store_true')
    args=parser.parse_args()
    calculated=cli()
    if args.url:
        live(args.url.rstrip('/'),args.smoke,calculated)
