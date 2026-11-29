# -*- coding: utf-8 -*-
"""主链路集成测试（Python，避免 PowerShell/curl 转义问题）"""
import json, urllib.request, urllib.error, datetime, sys
sys.stdout.reconfigure(encoding="utf-8")

BASE = "http://127.0.0.1:8080/api/v1"

def call(method, path, token=None, body=None, params=None):
    url = BASE + path
    if params:
        qs = "&".join(f"{k}={v}" for k, v in params.items())
        url += ("&" if "?" in url else "?") + qs
    data = json.dumps(body).encode("utf-8") if body is not None else None
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=10) as r:
            return json.loads(r.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8")
        try: return json.loads(raw)
        except: return {"httpStatus": e.code, "raw": raw}

def login(u):
    r = call("POST", "/auth/login", body={"username": u, "credential": "123456"})
    return r["data"]["token"], r["data"]["userInfo"]

print("=== 1. 登录 ===")
admin_t, admin_u = login("admin")
cap_t, cap_u = login("captain")
print(f"admin roles={admin_u['roles']} captain roles={cap_u['roles']}")

now = datetime.datetime.now()
def fmt(d): return d.strftime("%Y-%m-%d %H:%M:%S")

print("\n=== 2. 发活动(跑团1) ===")
body = {"activity": {
    "clubId": 1, "typeCode": "1", "title": "主链路测试例跑",
    "startTime": fmt(now + datetime.timedelta(days=3)),
    "endTime": fmt(now + datetime.timedelta(days=3, hours=2)),
    "signDeadline": fmt(now + datetime.timedelta(days=2)),
    "placeName": "金沙滩", "quota": 2, "feeAmount": 0,
    "signWindowBefore": 30, "signWindowAfter": 30
}}
r = call("POST", "/activities", cap_t, body)
print("发活动:", r.get("code"), r.get("message"), "id=", r.get("data"))
act_id = r.get("data")
if not act_id:
    print("活动创建失败，终止"); sys.exit(1)

print("\n=== 3. 提交审核 + 管理员审核 ===")
print("submit:", call("POST", f"/activities/{act_id}/submit", cap_t).get("code"))
print("audit:", call("PUT", f"/activities/{act_id}/audit", admin_t, params={"pass": "true"}).get("code"))
d = call("GET", f"/activities/{act_id}", cap_t)["data"]
print(f"状态={d['status']}(2报名中) 名额={d['quota']} 已报名={d['enrolledCount']}")

print("\n=== 4. 报名: runner3/runner4/runner1 报2名额 ===")
for u in ["runner3", "runner4", "runner1"]:
    t, _ = login(u)
    r = call("POST", f"/activities/{act_id}/signup", t, body={"emergencyName": "张三", "emergencyPhone": "139", "healthPromise": True})
    print(f"  {u}: code={r.get('code')} {r.get('message','')} signupId={r.get('data')}")
d = call("GET", f"/activities/{act_id}", cap_t)["data"]
print(f"报名后 enrolledCount={d['enrolledCount']}/{d['quota']} (应=2)")

print("\n=== 5. 取消报名: runner3 取消(应释放名额并递补候补) ===")
r3t, _ = login("runner3")
r = call("DELETE", f"/activities/{act_id}/signup", r3t)
print("取消:", r.get("code"), r.get("message"))
d = call("GET", f"/activities/{act_id}", cap_t)["data"]
print(f"取消后 enrolledCount={d['enrolledCount']} (候补递补后应仍=2)")

print("\n=== 6. 报名名单 ===")
r = call("GET", f"/activities/{act_id}/signups", cap_t, params={"pageNum": 1, "pageSize": 10})
print("名单数:", r["data"]["total"])
for s in r["data"]["list"]:
    print(f"  用户{s['userId']} 状态={s['status']}(1已报名)")
