# -*- coding: utf-8 -*-
"""缓冲期回归：主链路 + 权限修复验证"""
import json, urllib.request, urllib.error, datetime, sys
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

print("=== 权限回归（技术债修复验证） ===")
# 无token → 401
s,_ = call("GET","/profile"); print(f"  无token profile: HTTP {s} (期望401) {'OK' if s==401 else 'FAIL'}")
r1 = login("runner1")
# 跑友访问 admin 用户管理 → 403
s,_ = call("GET","/users",r1); print(f"  runner访问/users: HTTP {s} (期望403) {'OK' if s==403 else 'FAIL'}")
# 跑友访问跑团1入团申请列表 → 403（非本团管理）
s,_ = call("GET","/clubs/1/join-applies",r1); print(f"  runner访问入团审核列表: HTTP {s} (期望403) {'OK' if s==403 else 'FAIL'}")
# 跑友发布活动到跑团1 → 403（非团长）
cap = login("captain")
s,r = call("POST","/activities",r1,body={"activity":{"clubId":1,"typeCode":"1","title":"越权测试","startTime":"2026-12-20 08:00:00","endTime":"2026-12-20 10:00:00","signDeadline":"2026-12-19 08:00:00","quota":5}})
print(f"  runner发活动到跑团1: HTTP {s} {'OK(403)' if s==403 else 'code='+str(r.get('code'))}")

print("\n=== 主链路回归（团长captain发活动→报名） ===")
n = datetime.datetime.now()
fmt = lambda d: d.strftime("%Y-%m-%d %H:%M:%S")
body = {"activity":{"clubId":1,"typeCode":"1","title":"回归测试例跑","startTime":fmt(n+datetime.timedelta(days=3)),"endTime":fmt(n+datetime.timedelta(days=3,hours=2)),"signDeadline":fmt(n+datetime.timedelta(days=2)),"placeName":"金沙滩","quota":2,"feeAmount":0}}
s,r = call("POST","/activities",cap,body); aid = r.get("data")
print(f"  团长发活动: code={r.get('code')} id={aid} {'OK' if aid else 'FAIL'}")
print(f"  提交审核: {call('POST',f'/activities/{aid}/submit',cap)[1].get('code')}")
admin = login("admin")
print(f"  管理员审核: {call('PUT',f'/activities/{aid}/audit',admin,params={'pass':'true'})[1].get('code')}")
r3 = login("runner3")
s,r = call("POST",f"/activities/{aid}/signup",r3,body={"emergencyName":"张三","emergencyPhone":"139","healthPromise":True})
print(f"  成员报名: code={r.get('code')} {'OK' if r.get('code')==0 else 'FAIL'}")
# 非本团成员（runner1已在跑团1，用另一个不在团的用户? 全在团）跳过
print("\n=== 演示数据抽样 ===")
s,r = call("GET","/activities",cap,params={"pageNum":1,"pageSize":20})
print(f"  活动总数: {r['data']['total']}")
