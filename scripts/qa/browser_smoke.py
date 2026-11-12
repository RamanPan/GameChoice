"""Stdlib CDP smoke runner; use browser-smoke.ps1 for isolated lifecycle."""
if not __debug__:
    raise SystemExit("QA smoke requires assertions: remove -O/PYTHONOPTIMIZE")
import base64
import json
import secrets
import socket
import struct
import subprocess
import sys
import time
import urllib.request
from pathlib import Path

base = 'http://127.0.0.1:' + sys.argv[1]
debug_port = int(sys.argv[2])
targets = json.load(urllib.request.urlopen('http://127.0.0.1:' + str(debug_port) + '/json'))
target = next(item for item in targets if item['type'] == 'page')
from urllib.parse import urlsplit
url = urlsplit(target['webSocketDebuggerUrl'])
sock = socket.create_connection((url.hostname, url.port), timeout=15)
key = base64.b64encode(secrets.token_bytes(16)).decode()
sock.sendall(('GET ' + url.path + ' HTTP/1.1\r\nHost: localhost\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: '
              + key + '\r\nSec-WebSocket-Version: 13\r\n\r\n').encode())
header = b''
while not header.endswith(b'\r\n\r\n'):
    header += sock.recv(1)
assert header.split(b' ', 2)[1] == b'101', header.splitlines()[0]
sequence = 0
request_log = []
cookie_log = []

def send_frame(data, opcode=1):
    mask = secrets.token_bytes(4)
    length = len(data)
    prefix = bytes([0x80 | opcode, 0x80 | length]) if length < 126 else (
        bytes([0x80 | opcode, 0x80 | 126]) + struct.pack('!H', length) if length < 65536 else
        bytes([0x80 | opcode, 0x80 | 127]) + struct.pack('!Q', length))
    sock.sendall(prefix + mask + bytes(value ^ mask[index % 4] for index, value in enumerate(data)))

def read_exact(length):
    result = b''
    while len(result) < length:
        part = sock.recv(length - len(result))
        if not part:
            raise RuntimeError('Browser closed connection')
        result += part
    return result

def receive():
    while True:
        head = read_exact(2)
        opcode = head[0] & 15
        length = head[1] & 127
        if length == 126:
            length = struct.unpack('!H', read_exact(2))[0]
        elif length == 127:
            length = struct.unpack('!Q', read_exact(8))[0]
        mask = read_exact(4) if head[1] & 128 else None
        payload = read_exact(length)
        if mask:
            payload = bytes(value ^ mask[index % 4] for index, value in enumerate(payload))
        if opcode == 9:
            send_frame(payload, 10)
        elif opcode == 1:
            return json.loads(payload)

def call(method, params=None):
    global sequence
    sequence += 1
    send_frame(json.dumps({'id': sequence, 'method': method, 'params': params or {}}).encode())
    while True:
        result = receive()
        if result.get('method') == 'Network.requestWillBeSentExtraInfo':
            cookie_log.append({'id':result['params']['requestId'], 'cookies':[{'name':item['cookie']['name'],'blocked':item.get('blockedReasons',[])} for item in result['params'].get('associatedCookies',[])]})
        if result.get('method') == 'Network.requestWillBeSent':
            request = result['params']['request']
            if request.get('method') == 'POST':
                from urllib.parse import parse_qs
                data = parse_qs(request.get('postData', ''), keep_blank_values=True)
                request_log.append({'path':urlsplit(request['url']).path,'fields':list(data),'csrfLength':len(data.get('_csrf',[''])[0])})
        if result.get('id') == sequence:
            if 'error' in result:
                raise RuntimeError('Browser protocol error: ' + method)
            return result.get('result', {})

def evaluate(expression):
    result = call('Runtime.evaluate', {'expression': expression, 'returnByValue': True, 'awaitPromise': True})
    if 'exceptionDetails' in result:
        raise RuntimeError('Browser evaluation failed')
    return result['result'].get('value')

def wait(expression):
    deadline = time.monotonic() + 12
    while time.monotonic() < deadline:
        if evaluate(expression):
            return
        time.sleep(.15)
    info = evaluate('({path:location.pathname,title:document.title,alerts:Array.from(document.querySelectorAll("[role=alert]")).map(x=>x.textContent),invalid:Array.from(document.querySelectorAll(":invalid")).map(x=>x.name)})')
    Path('target/qa/browser-failure.json').write_text(json.dumps(info), encoding='utf-8')
    Path('target/qa/browser-request-metadata.json').write_text(json.dumps(request_log), encoding='utf-8')
    Path('target/qa/browser-cookie-metadata.json').write_text(json.dumps(cookie_log), encoding='utf-8')
    raise RuntimeError('Browser condition timed out')

def navigate(path):
    call('Page.navigate', {'url': base + path})
    wait('document.readyState === "complete" && location.pathname === ' + json.dumps(path))

def fill(values, action):
    expression = ';'.join('document.getElementById(' + json.dumps(key) + ').value=' + json.dumps(value)
                          for key, value in values.items())
    evaluate(expression + ';document.querySelector(' + json.dumps('form[action="' + action + '"]') + ').requestSubmit()')



# Run only against the isolated database created by browser-smoke.ps1.
import re
import uuid
if not re.fullmatch(r'qa_browser_[0-9a-f]{32}', sys.argv[3]):
    raise SystemExit('Refusing a database outside the isolated QA namespace')
fixture_password = 'QA-Browser-42!' + secrets.token_hex(8)
admin_email = 'qa-admin@example.test'
user_email = 'qa-user@example.test'
checks = []

def database(sql):
    result = subprocess.run(['docker','compose','exec','-T','db','psql','-U',sys.argv[4],'-d',sys.argv[3],
                             '-v','ON_ERROR_STOP=1','-t','-A','-c',sql],capture_output=True)
    if result.returncode: raise RuntimeError('Isolated fixture database operation failed')
    return result.stdout.decode().strip()

def api(path,payload,token=None):
    headers={'Content-Type':'application/json'}
    if token: headers['Authorization']='Bearer '+token
    request=urllib.request.Request(base+path,data=json.dumps(payload).encode(),headers=headers)
    return json.load(urllib.request.urlopen(request))

try:
    account=api('/api/v1/auth/register',{'email':admin_email,'password':fixture_password,'displayName':'QA admin'})
    admin_id=str(uuid.UUID(account['id']))
    database("INSERT INTO user_roles(user_id,role_code) VALUES ('"+admin_id+"','ADMIN')")
    token=api('/api/v1/auth/login',{'email':admin_email,'password':fixture_password})['accessToken']
    preferred=api('/api/v1/admin/genres',{'name':'Preferred'},token)['id']
    excluded=api('/api/v1/admin/genres',{'name':'Excluded'},token)['id']
    game_ids=[]
    for title in ['QA first','QA second','QA third']:
        game_ids.append(api('/api/v1/admin/games',{'title':title,'releaseYear':2020,'priceRub':1000,'diskGb':20,
            'playerRating':90,'criticRating':90,'criticRatingSource':'SYNTHETIC','criticRatingUpdatedAt':'2026-01-01T00:00:00Z',
            'mainStoryHours':15,'difficulty':3,'dataSource':'QA_SYNTHETIC','dataUpdatedAt':'2026-01-01T00:00:00Z',
            'coverUrl':base+'/assets/nonexistent-qa-cover.png','genreIds':[preferred],'languages':['ru'],
            'platforms':['WINDOWS'],'modes':['SINGLE_PLAYER'],'ageRating':'12+','is_demo':True},token)['id'])
    call('Page.enable');call('Network.enable')
    navigate('/register')
    fill({'email':user_email,'password':fixture_password,'displayName':'QA user'},'/register')
    wait('location.pathname==="/login" && location.search.includes("registered") && document.readyState==="complete"')
    checks.append('browser_registration')
    fill({'email':user_email,'password':fixture_password},'/login')
    wait('location.pathname==="/profile" && document.readyState==="complete"')
    cookies=call('Network.getCookies',{'urls':[base]})['cookies']
    auth_cookie=next(c for c in cookies if c['name']=='game_selector_token')
    assert auth_cookie['httpOnly'] and auth_cookie['sameSite']=='Lax'
    assert not evaluate('localStorage.length || sessionStorage.length')
    assert evaluate('fetch("/api/v1/profile",{method:"PATCH",headers:{"Content-Type":"application/json"},body:"{}"}).then(r=>r.status)')==401
    assert evaluate('fetch("/profile",{method:"POST",headers:{"Content-Type":"application/x-www-form-urlencoded"},body:"displayName=bad"}).then(r=>r.status)')==403
    assert evaluate('fetch("/admin/games").then(r=>r.status)')==403
    checks.append('cookie_api_csrf_and_admin_isolation')
    navigate('/games')
    assert evaluate('document.querySelectorAll(".game-card").length')==3
    navigate('/games/'+str(game_ids[0]))
    wait('document.querySelector("img.game-cover").getAttribute("src")==="/assets/game-cover.svg"')
    checks.append('catalog_detail_cover_fallback')
    navigate('/scenarios/new')
    values={'name':'QA eight goals','target-0':'2000','target-1':'80','target-2':'80','min-3':'10','max-3':'20',
            'target-4':'80','target-5':'3','target-6':'2020','target-7':'100'}
    for key,value in values.items(): evaluate('document.getElementById('+json.dumps(key)+').value='+json.dumps(value))
    for key,value in {'preferredGenreIds':str(preferred),'excludedGenreIds':str(excluded),'allowedPlatforms':'WINDOWS',
                      'allowedLanguages':'ru','allowedModes':'SINGLE_PLAYER','allowedAgeRatings':'12+'}.items():
        evaluate('Array.from(document.getElementById('+json.dumps(key)+').options).forEach(x=>x.selected=(x.value==='+json.dumps(value)+'))')
    evaluate('document.getElementById("preferredGenreIds").dispatchEvent(new Event("change",{bubbles:true}))')
    assert evaluate('document.querySelector("[data-active-count]").textContent')=='8'
    fill({},'/scenarios')
    wait('location.pathname.startsWith("/scenarios/") && location.pathname.endsWith("/edit") && document.readyState==="complete"')
    scenario_id=evaluate('location.pathname.split("/")[2]')
    fill({},'/scenarios/'+scenario_id+'/run')
    wait('location.pathname.startsWith("/selections/") && document.readyState==="complete"')
    result_path=evaluate('location.pathname')
    assert evaluate('document.body.textContent.includes("QA first") && document.body.textContent.includes("максимальный взвешенный нормализованный штраф")')
    assert evaluate('document.querySelectorAll("details strong.d-block").length')>=2
    call('Emulation.setDeviceMetricsOverride',{'width':390,'height':844,'deviceScaleFactor':1,'mobile':True})
    assert evaluate('document.documentElement.scrollWidth<=innerWidth')
    Path('target/qa/result-mobile.png').write_bytes(base64.b64decode(call('Page.captureScreenshot',{'format':'png','captureBeyondViewport':True})['data']))
    evaluate('document.querySelectorAll("input[name=gameIds]").forEach(x=>x.checked=true)')
    fill({},result_path+'/compare')
    wait('location.pathname.endsWith("/compare") && document.readyState==="complete"')
    assert evaluate('document.body.textContent.includes("QA third") && document.body.textContent.includes("Preferred") && document.body.textContent.includes("WINDOWS")')
    assert evaluate('document.documentElement.scrollWidth<=innerWidth')
    Path('target/qa/compare-mobile.png').write_bytes(base64.b64decode(call('Page.captureScreenshot',{'format':'png','captureBeyondViewport':True})['data']))
    assert evaluate('fetch('+json.dumps(result_path+'/compare?gameIds='+str(game_ids[0])+'&gameIds='+str(game_ids[1])+'&gameIds=999999')+').then(r=>r.status)')==400
    checks.append('real_python_result_explanation_compare_three')
    navigate('/scenarios/'+scenario_id+'/edit')
    version=evaluate('document.querySelector("input[name=version]").value')
    evaluate('document.getElementById("weight-0").value="5"')
    fill({},'/scenarios/'+scenario_id)
    wait('location.pathname.endsWith("/edit") && document.readyState==="complete" && document.querySelector("input[name=version]").value!=='+json.dumps(version))
    fill({},'/scenarios/'+scenario_id+'/run')
    wait('location.pathname.startsWith("/selections/") && location.pathname!=='+json.dumps(result_path)+' && document.readyState==="complete"')
    evaluate('document.querySelector('+json.dumps('nav a[href="/selections"]')+').click()')
    wait('location.pathname==="/selections" && document.readyState==="complete"')
    assert evaluate('document.querySelectorAll("article").length')==2
    assert database('SELECT count(*) FROM selection_results')=='2'
    checks.append('weight_change_new_result_history')
    fill({},'/logout');wait('location.pathname==="/login" && document.readyState==="complete"')
    fill({'email':admin_email,'password':fixture_password},'/login')
    wait('location.pathname==="/profile" && document.readyState==="complete"')
    assert evaluate('fetch('+json.dumps(result_path)+').then(r=>r.status)')==404
    navigate('/admin/games/'+str(game_ids[0])+'/edit')
    fill({'title':'QA edited live title','priceRub':'3000'},'/admin/games/'+str(game_ids[0]))
    wait('location.pathname==="/games/'+str(game_ids[0])+'" && document.querySelector("h1").textContent.includes("edited") && document.readyState==="complete"')
    fill({},'/logout');wait('location.pathname==="/login" && document.readyState==="complete"')
    fill({'email':user_email,'password':fixture_password},'/login')
    wait('location.pathname==="/profile" && document.readyState==="complete"')
    navigate(result_path)
    assert evaluate('document.body.textContent.includes("QA first") && !document.body.textContent.includes("QA edited live title")')
    checks.append('admin_edit_old_snapshot_unchanged_ownership')
    fill({},'/logout');wait('location.pathname==="/login" && document.readyState==="complete"')
    assert not any(c['name']=='game_selector_token' for c in call('Network.getCookies',{'urls':[base]})['cookies'])
    # Compare actual generated secrets, not just patterns. Never include their values in reports.
    logs='\n'.join(Path(p).read_text(encoding='utf-8',errors='replace') for p in sys.argv[5:])
    assert all(secret not in logs for secret in [fixture_password,token,auth_cookie['value']])
    assert not re.search(r'\beyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+',logs)
    checks.append('browser_logout_and_no_credentials_in_server_logs')
    report={'browser':'Chromium headless','checks':checks,'passed':len(checks),'failed':0,'skipped':0,'mobileWidth':390}
    Path('target/qa/browser-report.json').write_text(json.dumps(report,indent=2),encoding='utf-8')
    print(json.dumps(report))
finally:
    try:call('Browser.close')
    except Exception:pass
    sock.close()
