# -*- coding: utf-8 -*-
"""验证积分联动：报名+2、签到+5"""
import json, urllib.request, urllib.error, sys, datetime
sys.stdout.reconfigure(encoding="utf-8")
BASE = "http://127.0.0.1:8080/api/v1"

def call(method, path, token=None, body=None, params=None):
    url = BASE + path
    if params:
        url += ("&" if "?" in url else "?") + "&".join(f"{k}={v}" for k,v in params.items())
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Content-Type","application/json")
    if token: req.add_header("Authorization","Bearer "+token)
    try:
        with urllib.request.urlopen(req, timeout=15) as r:
            return r.status, json.loads(r.read().decode())
    except urllib.error.HTTPError as e:
        try: return e.code, json.loads(e.read().decode())
        except: return e.code, {}

def login(u):
    s,r = call("POST","/auth/login",body={"username":u,"credential":"123456"})
    return r["data"]["token"]

cap = login("captain"); admin = login("admin")

# 建一个报名中活动
n = datetime.datetime.now()
fmt = lambda d: d.strftime("%Y-%m-%d %H:%M:%S")
body = {"activity":{"clubId":1,"typeCode":"1","title":"积分联动测试","startTime":fmt(n+datetime.timedelta(hours=2)),"endTime":fmt(n+datetime.timedelta(hours=4)),"signDeadline":fmt(n+datetime.timedelta(hours=1)),"placeName":"测试点","quota":10,"feeAmount":0}}
s,r = call("POST","/activities",cap,body); aid = r["data"]
call("POST",f"/activities/{aid}/submit",cap)
call("PUT",f"/activities/{aid}/audit",admin,params={"pass":"true"})
print(f"活动 {aid} 已创建并审核通过(报名中)")

# runner3 报名前积分
r3 = login("runner3")
s,r = call("GET","/my/points",r3); before = r["data"]["balance"]
print(f"报名前 runner3 balance={before}")

# 报名
s,r = call("POST",f"/activities/{aid}/signup",r3,body={"emergencyName":"张三","healthPromise":True})
print(f"报名 code={r.get('code')}")

# 报名后积分
s,r = call("GET","/my/points",r3); after = r["data"]["balance"]
print(f"报名后 runner3 balance={after} (应=before+2)")

# 积分明细
s,r = call("GET","/my/point-logs",r3)
logs = r["data"]["list"]
print(f"积分明细条数={r['data']['total']}")
for L in logs[:5]:
    print(f"  bizType={L.get('bizType')} change={L.get('changeValue')} balance={L.get('balanceAfter')}")

# 重复报名（应被拒，且积分不重复加）
s,r = call("POST",f"/activities/{aid}/signup",r3,body={"healthPromise":True})
print(f"重复报名 code={r.get('code')} (期望4003)")
s,r = call("GET","/my/points",r3)
print(f"重复报名后 balance={r['data']['balance']} (不应再变)")
