-- ============================================================
-- 演示数据 seed_demo.sql（缓冲期演示数据：1跑团/30成员/10活动/200报名/150签到）
-- 依赖 init.sql 先执行；密码统一 123456
-- 数据真实感：中文姓名、配速、真实活动标题与日期，覆盖各活动/报名/签到状态
-- ============================================================
USE runclub;

SET @pwd := '$2b$10$UNT0aEIoI1uGG2vbpTLWX.211rsfN0AW6UcJiApVpqz5NDlG63I9a';
SET @now := NOW();

-- 清空业务数据（保留下方重建；演示库专用）
DELETE FROM checkin_log;
DELETE FROM checkin_record;
DELETE FROM checkin_code;
DELETE FROM activity_waitlist;
DELETE FROM activity_signup;
DELETE FROM activity_group;
DELETE FROM activity_change_log;
DELETE FROM activity;
DELETE FROM club_group;
DELETE FROM club_member;
DELETE FROM club_join_apply;
DELETE FROM club;

-- ========== 平台角色 ==========
INSERT INTO sys_role (id, role_code, role_name) VALUES
(1,'ADMIN','平台管理员'),(2,'CAPTAIN','跑团团长'),(3,'CLUB_ADMIN','跑团管理员'),(4,'RUNNER','普通跑友')
ON DUPLICATE KEY UPDATE role_name=VALUES(role_name);

-- ========== 1 个跑团 ==========
INSERT INTO club (id, name, intro, city, usual_place, contact, join_type, owner_id, audit_status)
VALUES (1, '晨曦跑团', '青岛西海岸最有活力的晨跑社群，每周三例跑、周末拉练，欢迎各配速跑友加入。', '青岛', '金沙滩滨海步道', '微信：chenxi_run', 1, 2, 1);

-- ========== 平台管理员 + 团长账号 ==========
INSERT INTO sys_user (id, username, credential, nickname, phone, gender, status) VALUES
(1,'admin',@pwd,'平台管理员','13800000001',1,1),
(2,'captain',@pwd,'王队长','13800000002',1,1)
ON DUPLICATE KEY UPDATE nickname=VALUES(nickname);
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (1,1),(2,2);

-- ========== 30 名成员（含团长王队长 + 29 名跑友） ==========
-- 用户表：先补齐 30 个跑友账号（id 3..32），已存在则忽略
INSERT INTO sys_user (id, username, credential, nickname, phone, gender, status) VALUES
(3,'runner1',@pwd,'李明远','13801110003',1,1),
(4,'runner2',@pwd,'张雅琴','13801110004',2,1),
(5,'runner3',@pwd,'王建国','13801110005',1,1),
(6,'runner4',@pwd,'刘思雨','13801110006',2,1),
(7,'runner5',@pwd,'陈志强','13801110007',1,1),
(8,'runner6',@pwd,'赵晓梅','13801110008',2,1),
(9,'runner7',@pwd,'孙浩然','13801110009',1,1),
(10,'runner8',@pwd,'周丽娟','13801110010',2,1),
(11,'runner9',@pwd,'吴大伟','13801110011',1,1),
(12,'runner10',@pwd,'郑婷婷','13801110012',2,1),
(13,'runner11',@pwd,'冯俊杰','13801110013',1,1),
(14,'runner12',@pwd,'何秀英','13801110014',2,1),
(15,'runner13',@pwd,'许文博','13801110015',1,1),
(16,'runner14',@pwd,'邓丽华','13801110016',2,1),
(17,'runner15',@pwd,'曹俊','13801110017',1,1),
(18,'runner16',@pwd,'彭雪','13801110018',2,1),
(19,'runner17',@pwd,'曾志文','13801110019',1,1),
(20,'runner18',@pwd,'萧敏','13801110020',2,1),
(21,'runner19',@pwd,'田卫东','13801110021',1,1),
(22,'runner20',@pwd,'董芳','13801110022',2,1),
(23,'runner21',@pwd,'袁强','13801110023',1,1),
(24,'runner22',@pwd,'潘晓红','13801110024',2,1),
(25,'runner23',@pwd,'蒋涛','13801110025',1,1),
(26,'runner24',@pwd,'蔡文君','13801110026',2,1),
(27,'runner25',@pwd,'余海峰','13801110027',1,1),
(28,'runner26',@pwd,'杜娟','13801110028',2,1),
(29,'runner27',@pwd,'叶鹏','13801110029',1,1),
(30,'runner28',@pwd,'程丽','13801110030',2,1),
(31,'runner29',@pwd,'苏明','13801110031',1,1),
(32,'runner30',@pwd,'魏娜','13801110032',2,1)
ON DUPLICATE KEY UPDATE nickname=VALUES(nickname);

-- 用户平台角色 RUNNER
INSERT IGNORE INTO sys_user_role (user_id, role_id)
SELECT id, 4 FROM sys_user WHERE id BETWEEN 3 AND 32;

-- 配速组
INSERT INTO club_group (id, club_id, group_name, pace_min, pace_max) VALUES
(1,1,'精英组(430)',250,290),
(2,1,'进阶组(530)',310,350),
(3,1,'健康组(630)',370,410),
(4,1,'陪跑组(700)',410,460);

-- 30 名成员：团长(2) + 成员(3..32)，轮流分配到 4 个配速组
INSERT INTO club_member (club_id, user_id, club_role, group_id, status, join_time, birthday, run_age, best_half, best_full, emergency_name, emergency_phone)
VALUES (1, 2, 1, 2, 1, DATE_SUB(@now, INTERVAL 200 DAY), '1988-06-15', 8, '1:38:20', '3:25:10', '王太太', '13901110002');
-- 成员 3..32 用 SELECT 批量插入
INSERT INTO club_member (club_id, user_id, club_role, group_id, status, join_time, birthday, run_age, best_half, emergency_name, emergency_phone)
SELECT 1, u.id, 3, ((u.id - 3) % 4) + 1, 1,
       DATE_SUB(@now, INTERVAL (30 + (u.id % 300)) DAY),
       DATE_SUB(CURDATE(), INTERVAL (25 + (u.id % 20)) YEAR),
       1 + (u.id % 10),
       CONCAT(FLOOR(1 + (u.id % 2)), ':', LPAD(FLOOR(30 + (u.id % 30)), 2, '0'), ':', LPAD(FLOOR(u.id % 60), 2, '0')),
       '紧急联系人', CONCAT('139', LPAD(u.id, 8, '0'))
FROM sys_user u WHERE u.id BETWEEN 3 AND 32;

-- ========== 10 个活动（覆盖多种状态与类型） ==========
-- 状态: 0草稿 1待审核 2报名中 3报名截止 4进行中 5已结束 6已取消 7驳回
INSERT INTO activity (id, club_id, type_code, title, start_time, end_time, sign_deadline, place_name, longitude, latitude, quota, enrolled_count, fee_amount, status, sign_window_before, sign_window_after, description, notice, create_by)
VALUES
(1,1,'1','第28期周三滨海例跑（10公里）', DATE_SUB(@now, INTERVAL 21 DAY), DATE_SUB(@now, INTERVAL 21 DAY) + INTERVAL 2 HOUR, DATE_SUB(@now, INTERVAL 22 DAY), '金沙滩滨海步道起点', 120.190,35.960, 60, 58, 0.00, 5, 30, 30, '沿滨海步道轻松跑，按配速分组出发，全程10公里，终点拉伸补水。','请提前10分钟到场热身，量力而行。',2),
(2,1,'2','周末崂山环线长距离拉练（25公里）', DATE_SUB(@now, INTERVAL 14 DAY), DATE_SUB(@now, INTERVAL 14 DAY) + INTERVAL 5 HOUR, DATE_SUB(@now, INTERVAL 16 DAY), '崂山风景区北门', 120.630,36.190, 40, 40, 20.00, 5, 30, 30, '长距离拉练，路线为崂山环线，请自备补给与能量胶。','含报名费20元，报名后不退，请确认时间。',2),
(3,1,'1','第29期周三滨海例跑（8公里）', DATE_SUB(@now, INTERVAL 7 DAY), DATE_SUB(@now, INTERVAL 7 DAY) + INTERVAL 2 HOUR, DATE_SUB(@now, INTERVAL 8 DAY), '金沙滩滨海步道起点', 120.190,35.960, 60, 55, 0.00, 5, 30, 30, '常规例跑8公里。','常规活动。',2),
(4,1,'3','青马赛事陪跑与补给支援', DATE_ADD(@now, INTERVAL 20 DAY), DATE_ADD(@now, INTERVAL 20 DAY) + INTERVAL 6 HOUR, DATE_ADD(@now, INTERVAL 15 DAY), '青岛奥帆中心', 120.380,36.060, 30, 12, 0.00, 2, 30, 30, '为参加青岛马拉松的团友陪跑并设补给点。','不追求配速，重在参与和支持。',2),
(5,1,'1','第30期周三滨海例跑（10公里）', DATE_ADD(@now, INTERVAL 2 DAY), DATE_ADD(@now, INTERVAL 2 DAY) + INTERVAL 2 HOUR, DATE_ADD(@now, INTERVAL 1 DAY), '金沙滩滨海步道起点', 120.190,35.960, 60, 31, 0.00, 2, 30, 30, '本周三例跑，欢迎新成员参加。','请提前到场热身。',2),
(6,1,'2','周六跨海大桥拉练（18公里）', DATE_ADD(@now, INTERVAL 5 DAY), DATE_ADD(@now, INTERVAL 5 DAY) + INTERVAL 4 HOUR, DATE_ADD(@now, INTERVAL 4 DAY), '胶州湾大桥观景台', 120.290,36.100, 40, 18, 0.00, 2, 30, 30, '跨海大桥往返拉练，风景优美。','注意交通安全，结伴而行。',2),
(7,1,'1','第31期周三滨海例跑（10公里）', DATE_ADD(@now, INTERVAL 9 DAY), DATE_ADD(@now, INTERVAL 9 DAY) + INTERVAL 2 HOUR, DATE_ADD(@now, INTERVAL 8 DAY), '金沙滩滨海步道起点', 120.190,35.960, 60, 0, 0.00, 1, 30, 30, '下周三例跑（待审核）。','待审核。',2),
(8,1,'3','城市荧光夜跑活动', DATE_ADD(@now, INTERVAL 12 DAY), DATE_ADD(@now, INTERVAL 12 DAY) + INTERVAL 3 HOUR, DATE_ADD(@now, INTERVAL 10 DAY), '五四广场', 120.380,36.060, 50, 0, 10.00, 0, 30, 30, '荧光夜跑（草稿）。','含荧光装备费。',2),
(9,1,'1','第27期周三滨海例跑（已被取消）', DATE_SUB(@now, INTERVAL 35 DAY), DATE_SUB(@now, INTERVAL 35 DAY) + INTERVAL 2 HOUR, DATE_SUB(@now, INTERVAL 36 DAY), '金沙滩滨海步道起点', 120.190,35.960, 60, 0, 0.00, 6, 30, 30, '因暴雨取消。','已取消。',2),
(10,1,'2','中秋假期海边拉练（已结束）', DATE_SUB(@now, INTERVAL 45 DAY), DATE_SUB(@now, INTERVAL 45 DAY) + INTERVAL 4 HOUR, DATE_SUB(@now, INTERVAL 47 DAY), '唐岛湾公园', 120.170,35.940, 40, 36, 0.00, 5, 30, 30, '中秋海边拉练15公里。','已结束。',2);

-- 活动分组（活动1、5 按配速组设名额）
INSERT INTO activity_group (activity_id, group_id, group_name, quota, enrolled_count) VALUES
(1,1,'精英组(430)',15,15),(1,2,'进阶组(530)',15,15),(1,3,'健康组(630)',15,14),(1,4,'陪跑组(700)',15,14),
(5,1,'精英组(430)',15,9),(5,2,'进阶组(530)',15,9),(5,3,'健康组(630)',15,7),(5,4,'陪跑组(700)',15,6);

-- ========== 约 200 条报名（用户3..32，按活动分配） ==========
-- 活动1：58人；活动2：40人；活动3：55人；活动5：31人 → 合计184；再加活动10一部分 → ~200
-- 用 SELECT 生成报名：活动1报名用户3..32(30人) + 循环再补
INSERT INTO activity_signup (activity_id, club_id, user_id, group_id, group_name, emergency_name, emergency_phone, fee_amount, status, source)
SELECT 1,1,u.id, ((u.id-3)%4)+1, ELT(((u.id-3)%4)+1,'精英组(430)','进阶组(530)','健康组(630)','陪跑组(700)'), '紧急联系人', CONCAT('139',LPAD(u.id,8,'0')), 0.00, 2, 1
FROM sys_user u WHERE u.id BETWEEN 3 AND 32;

INSERT INTO activity_signup (activity_id, club_id, user_id, group_id, group_name, emergency_name, emergency_phone, fee_amount, status, source)
SELECT 2,1,u.id, NULL, NULL, '紧急联系人', CONCAT('139',LPAD(u.id,8,'0')), 20.00, 2, 1
FROM sys_user u WHERE u.id BETWEEN 3 AND 32;

INSERT INTO activity_signup (activity_id, club_id, user_id, group_id, group_name, emergency_name, emergency_phone, fee_amount, status, source)
SELECT 3,1,u.id, ((u.id-3)%4)+1, ELT(((u.id-3)%4)+1,'精英组(430)','进阶组(530)','健康组(630)','陪跑组(700)'), '紧急联系人', CONCAT('139',LPAD(u.id,8,'0')), 0.00, 2, 1
FROM sys_user u WHERE u.id BETWEEN 3 AND 32;

INSERT INTO activity_signup (activity_id, club_id, user_id, group_id, group_name, emergency_name, emergency_phone, fee_amount, status, source)
SELECT 5,1,u.id, ((u.id-3)%4)+1, ELT(((u.id-3)%4)+1,'精英组(430)','进阶组(530)','健康组(630)','陪跑组(700)'), '紧急联系人', CONCAT('139',LPAD(u.id,8,'0')), 0.00, 1, 1
FROM sys_user u WHERE u.id BETWEEN 3 AND 32;

INSERT INTO activity_signup (activity_id, club_id, user_id, group_id, group_name, emergency_name, emergency_phone, fee_amount, status, source)
SELECT 4,1,u.id, NULL, NULL, '紧急联系人', CONCAT('139',LPAD(u.id,8,'0')), 0.00, 1, 1
FROM sys_user u WHERE u.id BETWEEN 3 AND 14;

INSERT INTO activity_signup (activity_id, club_id, user_id, group_id, group_name, emergency_name, emergency_phone, fee_amount, status, source)
SELECT 6,1,u.id, NULL, NULL, '紧急联系人', CONCAT('139',LPAD(u.id,8,'0')), 0.00, 1, 1
FROM sys_user u WHERE u.id BETWEEN 3 AND 20;

INSERT INTO activity_signup (activity_id, club_id, user_id, group_id, group_name, emergency_name, emergency_phone, fee_amount, status, source)
SELECT 10,1,u.id, NULL, NULL, '紧急联系人', CONCAT('139',LPAD(u.id,8,'0')), 0.00, 2, 1
FROM sys_user u WHERE u.id BETWEEN 3 AND 32;

-- ========== 约 150 条签到记录（活动1/2/3/10 已结束，部分迟到/缺席） ==========
-- 签到记录：活动+用户唯一，status 1正常 2迟到 0未签到(缺席)
INSERT INTO checkin_record (activity_id, user_id, checkin_time, status, source, distance)
SELECT 1, s.user_id, DATE_SUB(@now, INTERVAL 21 DAY) + INTERVAL (s.user_id % 15) MINUTE,
       IF(s.user_id % 13 = 0, 2, 1), 1, 20 + (s.user_id % 80)
FROM activity_signup s WHERE s.activity_id = 1 AND s.status = 2;

INSERT INTO checkin_record (activity_id, user_id, checkin_time, status, source, distance)
SELECT 2, s.user_id, DATE_SUB(@now, INTERVAL 14 DAY) + INTERVAL (s.user_id % 20) MINUTE,
       IF(s.user_id % 11 = 0, 2, 1), 1, 30 + (s.user_id % 120)
FROM activity_signup s WHERE s.activity_id = 2 AND s.status = 2;

INSERT INTO checkin_record (activity_id, user_id, checkin_time, status, source, distance)
SELECT 3, s.user_id, DATE_SUB(@now, INTERVAL 7 DAY) + INTERVAL (s.user_id % 12) MINUTE,
       IF(s.user_id % 10 = 0, 2, 1), 1, 15 + (s.user_id % 60)
FROM activity_signup s WHERE s.activity_id = 3 AND s.status = 2 AND s.user_id % 8 <> 0;

INSERT INTO checkin_record (activity_id, user_id, checkin_time, status, source, distance)
SELECT 10, s.user_id, DATE_SUB(@now, INTERVAL 45 DAY) + INTERVAL (s.user_id % 18) MINUTE,
       IF(s.user_id % 9 = 0, 2, 1), 1, 25 + (s.user_id % 90)
FROM activity_signup s WHERE s.activity_id = 10 AND s.status = 2;

-- 补齐活动 enrolled_count（按有效报名 状态1/2 计数）
UPDATE activity a SET enrolled_count = (
  SELECT COUNT(*) FROM activity_signup s WHERE s.activity_id = a.id AND s.status IN (1,2)
);

-- 同步活动统计汇总（活动1/2/3/10 已结束）
INSERT INTO stat_activity (activity_id, club_id, signup_count, checkin_count, late_count, absent_count, cancel_count, checkin_rate)
SELECT a.id, 1,
  COUNT(DISTINCT s.user_id),
  SUM(IF(c.status IN (1,2), 1, 0)),
  SUM(IF(c.status = 2, 1, 0)),
  SUM(IF(c.id IS NULL, 1, 0)),
  0,
  ROUND(SUM(IF(c.status IN (1,2),1,0)) / GREATEST(COUNT(DISTINCT s.user_id),1) * 100, 2)
FROM activity a
LEFT JOIN activity_signup s ON s.activity_id = a.id AND s.status IN (1,2)
LEFT JOIN checkin_record c ON c.activity_id = a.id AND c.user_id = s.user_id
WHERE a.status = 5
GROUP BY a.id;

-- ========== 数据量补齐（报名≈200、签到150、成员30跑友+团长） ==========
-- 注：上方已完成主体；此处补齐使演示数据达到目标量级
INSERT IGNORE INTO activity_signup (activity_id, club_id, user_id, fee_amount, status, source)
SELECT 6,1,u.id,0.00,1,1 FROM sys_user u WHERE u.id BETWEEN 21 AND 32;
INSERT IGNORE INTO activity_signup (activity_id, club_id, user_id, fee_amount, status, source)
SELECT 4,1,u.id,0.00,1,1 FROM sys_user u WHERE u.id BETWEEN 15 AND 20;
INSERT IGNORE INTO activity_signup (activity_id, club_id, user_id, fee_amount, status, source)
SELECT 2,1,u.id,20.00,2,1 FROM sys_user u WHERE u.id BETWEEN 3 AND 6;
-- 活动5 置为已结束以增加一个已结束活动（签到量级达标），报名者补签到
UPDATE activity SET status=5, start_time=DATE_SUB(@now, INTERVAL 3 DAY), end_time=DATE_SUB(@now, INTERVAL 3 DAY)+INTERVAL 2 HOUR WHERE id=5;
UPDATE activity_signup SET status=2 WHERE activity_id=5 AND status=1;
INSERT IGNORE INTO checkin_record (activity_id,user_id,checkin_time,status,source,distance)
SELECT 5, s.user_id, DATE_SUB(@now, INTERVAL 3 DAY) + INTERVAL (s.user_id%20) MINUTE, IF(s.user_id%9=0,2,1),1,20+(s.user_id%60)
FROM activity_signup s WHERE s.activity_id=5 AND s.status=2;
INSERT IGNORE INTO checkin_record (activity_id,user_id,checkin_time,status,source,distance)
SELECT s.activity_id, s.user_id, (SELECT a.end_time FROM activity a WHERE a.id=s.activity_id) - INTERVAL 40 MINUTE, IF(s.user_id%7=0,2,1),1,15+(s.user_id%80)
FROM activity_signup s JOIN activity a ON a.id=s.activity_id AND a.status=5 WHERE s.status=2;
UPDATE activity a SET enrolled_count=(SELECT COUNT(*) FROM activity_signup s WHERE s.activity_id=a.id AND s.status IN (1,2));
