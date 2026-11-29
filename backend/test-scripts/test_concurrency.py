# -*- coding: utf-8 -*-
"""并发防超卖测试：N 个用户并发报名 50 名额活动，最终 enrolledCount 必须 <= 50"""
import json, urllib.request, urllib.error, datetime, sys, threading, subprocess, os
sys.stdout.reconfigure(encoding="utf-8")

BASE = "http://127.0.0.1:8080/api/v1"
ROOT = r"C:\Users\HP\Documents\deepseek-harness\default-workspace\runclub"
MYSQL = r"F:\MYSQL\MySQL Server 8.0\bin\mysql.exe"
CNF = os.path.join(ROOT, "db", ".my.cnf")

def mysql_exec(sql):
    subprocess.run([MYSQL, f"--defaults-extra-file={CNF}", "-e", sql],
                   capture_output=True, text=True, encoding="utf-8")

def mysql_query(sql):
    r = subprocess.run([MYSQL, f"--defaults-extra-file={CNF}", "-N", "-e", sql],
                       capture_output=True, text=True, encoding="utf-8")
    return r.stdout.strip()

def call(method, path, token=None, body=None, params=None):
    url = BASE + path
    if params:
        qs = "&".join(f"{k}={v}" for k, v in params.items())
        url += ("&" if "?" in url else "?") + qs
    data = json.dumps(body).encode("utf-8") if body is not None else None
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Content-Type", "application/json")
    if token: req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=20) as r:
            return json.loads(r.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        try: return json.loads(e.read().decode("utf-8"))
        except: return {"httpStatus": e.code}

def login(u):
    return call("POST", "/auth/login", body={"username": u, "credential": "123456"})["data"]["token"]

# ---- 准备：创建 60 个测试用户加入跑团1（用 BCrypt 同密码）----
print("=== 准备测试用户 ===")
pwd_hash = mysql_query("SELECT credential FROM runclub.sys_user WHERE username='runner1'")
# 批量插入 60 个用户 + 成员
vals = []
for i in range(1, 61):
    uname = f"loadtest{i}"
    vals.append(f"('{uname}','{pwd_hash}','压测用户{i}','1{30000000+i}',1,1)")
insert_sql = "INSERT INTO runclub.sys_user (username,credential,nickname,phone,gender,status) VALUES " + ",".join(vals) + ";"
mysql_exec(insert_sql)
# 分配 RUNNER 角色 + 加入跑团1
mysql_exec("INSERT INTO runclub.sys_user_role (user_id, role_id) SELECT id, 4 FROM runclub.sys_user WHERE username LIKE 'loadtest%';")
mysql_exec("INSERT INTO runclub.club_member (club_id, user_id, club_role, status, join_time) SELECT 1, id, 3, 1, NOW() FROM runclub.sys_user WHERE username LIKE 'loadtest%';")
uids = [r for r in mysql_query("SELECT id FROM runclub.sys_user WHERE username LIKE 'loadtest%' ORDER BY id").split("\n") if r]
print(f"已创建测试用户 {len(uids)} 个")

# ---- 创建 50 名额活动并置于报名中 ----
cap_t = login("captain"); admin_t = login("admin")
now = datetime.datetime.now()
def fmt(d): return d.strftime("%Y-%m-%d %H:%M:%S")
body = {"activity": {"clubId": 1, "typeCode": "1", "title": "并发压测活动50名额",
    "startTime": fmt(now + datetime.timedelta(days=5)),
    "endTime": fmt(now + datetime.timedelta(days=5, hours=2)),
    "signDeadline": fmt(now + datetime.timedelta(days=4)),
    "placeName": "测试地点", "quota": 50, "feeAmount": 0,
    "signWindowBefore": 30, "signWindowAfter": 30}}
act_id = call("POST", "/activities", cap_t, body)["data"]
call("POST", f"/activities/{act_id}/submit", cap_t)
call("PUT", f"/activities/{act_id}/audit", admin_t, params={"pass": "true"})
print(f"压测活动 id={act_id} 名额=50")

# ---- 并发：60 用户同时报名 ----
print(f"\n=== 60 用户并发报名（名额50）===")
results = {"success": 0, "full": 0, "other": 0}
lock = threading.Lock()

def worker(u, pwd):
    try:
        t = call("POST", "/auth/login", body={"username": u, "credential": "123456"})["data"]["token"]
        r = call("POST", f"/activities/{act_id}/signup", t, body={"healthPromise": True})
        code = r.get("code")
        with lock:
            if code == 0: results["success"] += 1
            elif code == 4001: results["full"] += 1
            else: results["other"] += 1
    except Exception as ex:
        with lock: results["other"] += 1

threads = []
for i, uid in enumerate(uids, 1):
    uname = mysql_query(f"SELECT username FROM runclub.sys_user WHERE id={uid}")
    th = threading.Thread(target=worker, args=(uname, None))
    threads.append(th)
for th in threads: th.start()
for th in threads: th.join()

print(f"结果: 成功={results['success']} 名额满={results['full']} 其他={results['other']}")

# ---- 核心校验：数据库 enrolledCount 与报名记录数 ----
enrolled = mysql_query(f"SELECT enrolled_count FROM runclub.activity WHERE id={act_id}")
valid_signups = mysql_query(f"SELECT COUNT(*) FROM runclub.activity_signup WHERE activity_id={act_id} AND status=1")
print(f"\n【校验】activity.enrolled_count = {enrolled}")
print(f"【校验】有效报名记录数 = {valid_signups}")
ok = int(enrolled) <= 50 and int(valid_signups) <= 50
print(f"\n{'✅ 通过：未超卖 (<=50)' if ok else '❌ 失败：超卖！'}")
print(f"enrolled_count={enrolled}, 报名记录={valid_signups}, 名额=50")
