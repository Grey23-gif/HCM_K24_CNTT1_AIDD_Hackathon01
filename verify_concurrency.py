"""Run once after fresh seed; reserves portions on 2026-12-28."""
import concurrent.futures
import json
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.error import HTTPError

def create(index):
    body = dict(menuItemId=6, companyName='Concurrent capacity '+str(index), deliveryDate='2026-12-28', quantity=20)
    try:
        with urlopen(Request('http://localhost:8080/api/orders', data=json.dumps(body).encode(), headers={'Content-Type':'application/json'}), timeout=20) as response:
            return dict(body=body, status=response.status, response=json.load(response))
    except HTTPError as error:
        return dict(body=body, status=error.code, response=json.load(error))

with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
    results = list(pool.map(create, range(2)))
Path('evidence').mkdir(exist_ok=True)
Path('evidence/concurrency-results.json').write_text(json.dumps(results, indent=2), encoding='utf-8')
assert sorted(result['status'] for result in results) == [201, 409], results
print('Concurrent creates: one 201, one 409; capacity not exceeded')
