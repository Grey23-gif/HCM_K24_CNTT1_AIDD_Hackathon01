"""Run against a freshly seeded local CateringBox backend. Mutates sample orders.
Usage: python verify_api.py. Never resets the database automatically.
"""
import json
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.error import HTTPError

evidence=[]
def call(method, path, expected=200, body=None):
    req=Request('http://localhost:8080/api'+path, method=method,
                data=json.dumps(body).encode() if body is not None else None,
                headers={'Content-Type':'application/json'})
    try:
        with urlopen(req, timeout=20) as res: status=res.status; data=json.load(res)
    except HTTPError as ex:
        status=ex.code; data=json.load(ex)
    evidence.append(dict(method=method,path=path,body=body,status=status,response=data))
    print(f'{method} {path}: {status} (expected {expected})')
    assert status==expected, data
    return data

try:
    assert call('GET','/health')['today']=='2026-12-16'
    report=call('GET','/reports?date=2026-12-15')
    assert (report['orderCount'],report['totalQuantity'],report['occupancyPercent'],report['revenue'])==(4,100,40,5338000)
    call('GET','/reports',400);call('GET','/reports?date=2026-02-30',400)
    assert [o['id'] for o in call('GET','/orders?date=2026-12-18')['orders']]==[5,6,7,8]
    assert [o['id'] for o in call('GET','/orders?date=2026-12-18&status=PENDING')['orders']]==[5,7]
    call('GET','/orders?date=2026-13-01',400)
    call('GET','/orders?status=INVALID',400)
    body=dict(menuItemId=4,companyName='Capacity verification',deliveryDate='2026-12-19',quantity=10)
    call('POST','/orders',409,body)
    call('POST','/orders',400,{**body,'quantity':4})
    call('POST','/orders',400,{**body,'deliveryDate':'2026-12-16'})
    call('POST','/orders',201,{**body,'quantity':5})
    call('POST','/orders/2/confirm');call('POST','/orders/2/confirm',409)
    call('POST','/orders/999999/confirm',404)
    before=call('GET','/orders/5')
    call('POST','/orders/5/quantity',409,{'newQuantity':46})
    after=call('GET','/orders/5');assert after==before
    data=call('POST','/orders/5/quantity',200,{'newQuantity':45})
    assert data['fee']==225000 and data['order']['baseAmount']==1800000
    assert len(call('GET','/orders/5')['history'])==1
    for body in ({},{'newQuantity':45},{'newQuantity':76},{'newQuantity':45.5},{'newQuantity':'46'}):
        call('POST','/orders/5/quantity',400,body)
    call('POST','/orders/9/quantity',409,{'newQuantity':19})
    call('POST','/orders/3/quantity',409,{'newQuantity':26})
    call('POST','/orders/1/quantity',409,{'newQuantity':31})
    call('POST','/orders/8/quantity',409,{'newQuantity':13})
    call('POST','/orders/999999/quantity',404,{'newQuantity':6})
    data=call('POST','/orders/10/quantity',200,{'newQuantity':35});assert data['fee']==797500
    call('POST','/orders/7/quantity',200,{'newQuantity':21})
    call('POST','/orders/7/quantity',200,{'newQuantity':22})
    call('POST','/orders/7/quantity',409,{'newQuantity':23})
    for body in ({'lateMinutes':-1},{'lateMinutes':1.5},{'lateMinutes':'abc'}):
        call('POST','/orders/1/deliver',400,body)
    data=call('POST','/orders/1/deliver')['order']
    assert (data['serviceFee'],data['vatAmount'],data['totalAmount'])==(68000,113000,1531000)
    data=call('POST','/orders/2/deliver',200,{'lateMinutes':30})['order'];assert data['serviceFee']==0
    data=call('POST','/orders/20/deliver',200,{'lateMinutes':29})['order'];assert data['serviceFee']==55000
    call('POST','/orders/1/confirm',409);call('POST','/orders/1/quantity',409,{'newQuantity':31})
    call('POST','/orders/3/deliver',409);call('POST','/orders/4/deliver',409)
    call('POST','/orders/999999/deliver',404)
    assert next(m for m in call('GET','/menu-items')['menuItems'] if m['id']==1)['dailyLimit']==60
    print(f'PASS: {len(evidence)} real HTTP checks against MySQL')
finally:
    Path('evidence').mkdir(exist_ok=True)
    Path('evidence/api-results.json').write_text(json.dumps(evidence,ensure_ascii=False,indent=2),encoding='utf-8')
