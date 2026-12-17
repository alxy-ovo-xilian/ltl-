# -*- coding: utf-8 -*-
"""补全模块联调冒烟：验证 M4-M8 接口连通性"""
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

admin = login("admin"); cap = login("captain"); runner = login("runner3")

print("== 1. 各角色登录 ==")
print("  admin/captain/runner3 token OK")

print("\n== 2. M5 平台看板（admin）==")
s,r = call("GET","/admin/dashboard",admin)
print(f"  code={r.get('code')} 数据={r.get('data')}")

print("\n== 3. M5 活动统计（captain，跑团1）==")
s,r = call("GET","/clubs/1/stats/activities",cap)
print(f"  code={r.get('code')} 活动数={len(r.get('data') or [])}")

print("\n== 4. M5 成员统计（captain）==")
s,r = call("GET","/clubs/1/stats/members",cap)
print(f"  code={r.get('code')} 成员数={len(r.get('data') or [])}")

print("\n== 5. M4 生成签到码（captain，活动1）==")
s,r = call("POST","/activities/1/checkin-code",cap)
print(f"  code={r.get('code')} token={'有' if r.get('data') else '无'} data={r.get('data')}")

print("\n== 6. M6 收费项目列表（captain，跑团1）==")
s,r = call("GET","/clubs/1/fee-items",cap)
print(f"  code={r.get('code')} 项目数={len(r.get('data') or [])}")

print("\n== 7. M7 积分规则列表（captain，跑团1）==")
s,r = call("GET","/clubs/1/point-rules",cap)
print(f"  code={r.get('code')} 规则数={len(r.get('data') or [])}")

print("\n== 8. M8 公告列表（captain，跑团1）==")
s,r = call("GET","/clubs/1/notices",cap)
print(f"  code={r.get('code')} 公告数={len(r.get('data') or [])}")

print("\n== 9. 我的积分（runner3）==")
s,r = call("GET","/my/points",runner)
print(f"  code={r.get('code')} data={r.get('data')}")

print("\n== 10. 我的消息（runner3）==")
s,r = call("GET","/messages",runner)
print(f"  code={r.get('code')} data={r.get('data')}")

print("\n== 11. 越权测试：runner3 访问平台看板（应403）==")
s,r = call("GET","/admin/dashboard",runner)
print(f"  HTTP={s} (期望403)")

print("\n== 12. 越权测试：runner3 生成签到码（应403，非团长）==")
s,r = call("POST","/activities/1/checkin-code",runner)
print(f"  HTTP={s} (期望403)")
