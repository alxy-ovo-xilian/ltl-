-- ============================================================
-- 路跑社群活动组织与签到管理系统  种子数据 seed.sql
-- 依赖 init.sql 先执行。所有测试账号密码统一为 123456
-- BCrypt($2b$10$, rounds=10) 与 Spring BCryptPasswordEncoder 兼容
-- ============================================================
USE runclub;

SET @pwd := '$2b$10$UNT0aEIoI1uGG2vbpTLWX.211rsfN0AW6UcJiApVpqz5NDlG63I9a';
SET @now := NOW();

-- ============================================================
-- 第一批  权限与组织
-- ============================================================

-- 角色
INSERT INTO sys_role (id, role_code, role_name, remark) VALUES
(1, 'ADMIN',       '平台管理员', '全平台管理'),
(2, 'CAPTAIN',     '跑团团长',   '本跑团管理'),
(3, 'CLUB_ADMIN',  '跑团管理员', '团长授权'),
(4, 'RUNNER',      '普通跑友',   '本人数据');

-- 用户(密码均为 123456)
INSERT INTO sys_user (id, username, credential, nickname, phone, gender, status) VALUES
(1, 'admin',   @pwd, '平台管理员',  '13800000001', 1, 1),
(2, 'captain', @pwd, '王队长',      '13800000002', 1, 1),
(3, 'runner1', @pwd, '小李飞跑',    '13800000003', 1, 1),
(4, 'runner2', @pwd, '晨跑的猫',    '13800000004', 2, 1),
(5, 'runner3', @pwd, '风一样的男',  '13800000005', 1, 1),
(6, 'runner4', @pwd, '慢跑也是一种态度', '13800000006', 2, 1);

-- 用户-平台角色
INSERT INTO sys_user_role (user_id, role_id) VALUES
(1,1),(2,2),(3,4),(4,4),(5,4),(6,4);

-- 权限(节选主菜单)
INSERT INTO sys_permission (id, parent_id, perm_code, perm_name, perm_type) VALUES
(1, 0, 'system',      '系统管理', 1),
(2, 1, 'system:user', '用户管理', 2),
(3, 0, 'club',        '跑团管理', 1),
(4, 0, 'activity',    '活动管理', 1),
(5, 0, 'checkin',     '签到管理', 1),
(6, 0, 'fee',         '费用管理', 1),
(7, 0, 'point',       '积分管理', 1),
(8, 0, 'content',     '相册公告', 1),
(9, 0, 'stats',       '统计报表', 1);

-- 字典类型与项
INSERT INTO sys_dict_type (id, dict_code, dict_name) VALUES
(1,'activity_type','活动类型'),
(2,'notice_type','公告类型'),
(3,'fee_type','费用类型'),
(4,'point_type','积分规则类型');

INSERT INTO sys_dict_item (dict_code, item_value, item_label, sort) VALUES
('activity_type','1','例跑',1),
('activity_type','2','周末拉练',2),
('activity_type','3','赛事陪跑',3),
('notice_type','1','跑团公告',1),
('notice_type','2','活动通知',2),
('fee_type','1','会费',1),
('fee_type','2','活动报名费',2),
('fee_type','3','其他',3),
('point_type','signup','报名积分',1),
('point_type','checkin','签到积分',2),
('point_type','streak','连续出勤',3),
('point_type','manual','手动调整',4);

-- 跑团(审核通过)
INSERT INTO club (id, name, intro, city, usual_place, contact, join_type, invite_code, owner_id, audit_status) VALUES
(1, '晨曦跑团', '青岛西海岸最活跃的晨跑社群，每周三例跑、周末长距离拉练。', '青岛', '金沙滩滨海步道', '微信：chenxi_run', 1, NULL, 2, 1),
(2, '海风夜跑团', '沿海夜跑，轻松配速，欢迎新手。', '青岛', '五四广场', '微信：haifeng_run', 2, 'HAIFENG2026', 2, 1);

-- 配速组
INSERT INTO club_group (id, club_id, group_name, pace_min, pace_max) VALUES
(1, 1, '430配速组', 250, 290),
(2, 1, '530配速组', 310, 350),
(3, 1, '630配速组', 370, 410);

-- 跑团成员
INSERT INTO club_member (club_id, user_id, club_role, group_id, status, join_time, birthday, run_age, best_half, best_full, emergency_name, emergency_phone) VALUES
(1, 2, 1, 2, 1, @now, '1990-05-12', 6, '1:42:30', '3:35:10', '王太太', '13900000002'),
(1, 3, 3, 1, 1, @now, '1995-03-08', 4, '1:38:20', '3:20:45', '李妈妈', '13900000003'),
(1, 4, 3, 2, 1, @now, '1998-11-20', 2, '1:55:00', NULL, '张先生', '13900000004'),
(1, 5, 3, 3, 1, @now, '1992-07-15', 3, '2:05:12', '4:30:00', '赵女士', '13900000005'),
(1, 6, 3, 3, 1, @now, '2000-01-01', 1, NULL, NULL, '孙同学', '13900000006'),
(2, 2, 1, NULL, 1, @now, NULL, NULL, NULL, NULL, NULL, NULL),
(2, 6, 3, NULL, 1, @now, NULL, NULL, NULL, NULL, NULL, NULL);

-- 入团申请(一条待审核)
INSERT INTO club_join_apply (club_id, user_id, apply_remark, status) VALUES
(2, 3, '朋友介绍，想加入夜跑团锻炼。', 0);

-- ============================================================
-- 第二批  活动与报名
-- ============================================================

-- 活动(覆盖多种状态: 2报名中/3报名截止/4进行中/5已结束/6已取消)
INSERT INTO activity (id, club_id, type_code, title, start_time, end_time, sign_deadline, place_name, longitude, latitude, quota, enrolled_count, fee_amount, sign_window_before, sign_window_after, description, notice, status, create_by) VALUES
(1, 1, '1', '周三滨海步道例跑10公里', DATE_ADD(@now, INTERVAL 2 DAY), DATE_ADD(@now, INTERVAL 2 DAY) + INTERVAL 2 HOUR, DATE_ADD(@now, INTERVAL 1 DAY), '金沙滩滨海步道起点', 120.190000, 35.960000, 30, 3, 0.00, 30, 30, '配速分组进行，全程约10公里，注意补水。', '请提前到场热身，量力而行。', 2, 2),
(2, 1, '2', '周六崂山环线拉练25公里', DATE_ADD(@now, INTERVAL 5 DAY), DATE_ADD(@now, INTERVAL 5 DAY) + INTERVAL 5 HOUR, DATE_ADD(@now, INTERVAL 3 DAY), '崂山风景区北门', 120.630000, 36.190000, 20, 20, 20.00, 30, 30, '长距离拉练，请自带补给。', '活动有报名费20元，报名后不退，请确认时间。', 2, 2),
(3, 1, '1', '上周五例跑8公里', DATE_SUB(@now, INTERVAL 7 DAY), DATE_SUB(@now, INTERVAL 7 DAY) + INTERVAL 2 HOUR, DATE_SUB(@now, INTERVAL 8 DAY), '金沙滩滨海步道', 120.190000, 35.960000, 30, 3, 0.00, 30, 30, '已结束的例跑。', '常规例跑。', 5, 2),
(4, 1, '3', '青马赛事陪跑', DATE_ADD(@now, INTERVAL 20 DAY), DATE_ADD(@now, INTERVAL 20 DAY) + INTERVAL 6 HOUR, DATE_ADD(@now, INTERVAL 15 DAY), '青岛奥帆中心', 120.380000, 36.060000, 10, 0, 0.00, 30, 30, '为跑马选手陪跑加油。', '陪跑不追求配速。', 1, 2),
(5, 2, '1', '海风夜跑8公里', DATE_ADD(@now, INTERVAL 3 DAY), DATE_ADD(@now, INTERVAL 3 DAY) + INTERVAL 2 HOUR, DATE_ADD(@now, INTERVAL 2 DAY), '五四广场', 120.380000, 36.060000, 15, 0, 0.00, 30, 30, '沿海夜跑。', '注意安全。', 2, 2);

-- 活动分组(活动1名额分配)
INSERT INTO activity_group (activity_id, group_id, group_name, quota, enrolled_count) VALUES
(1, 1, '430配速组', 10, 1),
(1, 2, '530配速组', 10, 1),
(1, 3, '630配速组', 10, 1);

-- 报名(活动1三人报名, 活动3已签到)
INSERT INTO activity_signup (id, activity_id, club_id, user_id, group_id, group_name, emergency_name, emergency_phone, fee_amount, status, source) VALUES
(1, 1, 1, 3, 1, '430配速组', '李妈妈', '13900000003', 0.00, 1, 1),
(2, 1, 1, 4, 2, '530配速组', '张先生', '13900000004', 0.00, 1, 1),
(3, 1, 1, 5, 3, '630配速组', '赵女士', '13900000005', 0.00, 1, 1),
(4, 3, 1, 3, 1, '430配速组', '李妈妈', '13900000003', 0.00, 2, 1),
(5, 3, 1, 4, 2, '530配速组', '张先生', '13900000004', 0.00, 2, 1),
(6, 3, 1, 5, 3, '630配速组', '赵女士', '13900000005', 0.00, 3, 1),
(7, 2, 1, 3, NULL, NULL, '李妈妈', '13900000003', 20.00, 1, 1);

-- 活动变更日志
INSERT INTO activity_change_log (activity_id, change_type, before_value, after_value, operator_id) VALUES
(1, '名额', '25', '30', 2);

-- ============================================================
-- 第三批  签到与费用
-- ============================================================

-- 签到码(活动3已结束)
INSERT INTO checkin_code (activity_id, code_token, token_hash, expire_time, status, create_by) VALUES
(3, 'tok_act3_abc123xyz', '$2b$10$placeholder_hash_act3', DATE_SUB(@now, INTERVAL 7 DAY) + INTERVAL 2 HOUR, 0, 2);

-- 签到记录(活动3签到情况: 2正常1缺席)
INSERT INTO checkin_record (activity_id, user_id, signup_id, checkin_time, status, source, distance) VALUES
(3, 3, 4, DATE_SUB(@now, INTERVAL 7 DAY), 1, 1, 25),
(3, 4, 5, DATE_SUB(@now, INTERVAL 7 DAY) + INTERVAL 10 MINUTE, 2, 1, 30),
(3, 5, 6, NULL, 0, 1, NULL);

-- 签到日志
INSERT INTO checkin_log (activity_id, user_id, token_digest, result, result_msg, ip, distance) VALUES
(3, 3, 'hash_act3', 1, '签到成功', '120.1.1.10', 25),
(3, 4, 'hash_act3', 2, '迟到签到', '120.1.1.11', 30),
(3, 6, 'hash_act3', 3, '未报名', '120.1.1.12', NULL);

-- 收费项目
INSERT INTO fee_item (id, club_id, item_name, item_type) VALUES
(1, 1, '晨曦跑团月度会费', 1),
(2, 1, '活动报名费', 2);

-- 收费标准
INSERT INTO fee_standard (item_id, club_id, amount, period, apply_scope, effect_time) VALUES
(1, 1, 30.00, 1, 1, @now),
(2, 1, 0.00, NULL, 1, @now);

-- 应收账单(会费 + 活动2报名费)
INSERT INTO fee_bill (id, club_id, item_id, activity_id, signup_id, user_id, period_key, amount, paid_amount, status) VALUES
(1, 1, 1, NULL, NULL, 3, '2026-11', 30.00, 30.00, 2),
(2, 1, 1, NULL, NULL, 4, '2026-11', 30.00, 0.00, 0),
(3, 1, 2, 2, 7, 3, NULL, 20.00, 20.00, 2);

-- 支付订单
INSERT INTO pay_order (order_no, bill_id, user_id, amount, pay_channel, status, pay_time, remark) VALUES
('ORD202611150001', 1, 3, 30.00, 2, 1, @now, '微信支付'),
('ORD202611150002', 3, 3, 20.00, 1, 1, @now, '模拟支付');

-- 退费记录
INSERT INTO fee_refund (bill_id, order_id, user_id, amount, reason, status) VALUES
(3, 2, 3, 20.00, '临时出差无法参加，申请退费。', 0);

-- ============================================================
-- 第四批  积分与内容
-- ============================================================

-- 积分规则
INSERT INTO point_rule (id, club_id, rule_code, rule_name, points, daily_limit, single_limit, version, effect_time) VALUES
(1, 1, 'SIGNUP',  '报名成功积分', 2, 10, 2, 'v1', @now),
(2, 1, 'CHECKIN', '签到成功积分', 5, 10, 5, 'v1', @now),
(3, 1, 'STREAK',  '连续出勤奖励', 10, 10, 10, 'v1', @now),
(4, 1, 'MANUAL',  '手动调整', 0, NULL, 50, 'v1', @now);

-- 积分账户
INSERT INTO point_account (club_id, user_id, total_point, balance) VALUES
(1, 3, 15, 15),
(1, 4, 7, 7),
(1, 5, 7, 7);

-- 积分流水(与账户余额对应)
INSERT INTO point_log (club_id, user_id, rule_id, biz_type, biz_id, change_value, balance_after, source, idempotent_key, remark) VALUES
(1, 3, 1, 'SIGNUP', 1, 2, 2, 1, 'SIGNUP:1:1', '报名活动1'),
(1, 3, 2, 'CHECKIN', 1, 5, 7, 1, 'CHECKIN:1:4', '活动3签到'),
(1, 3, 1, 'SIGNUP', 4, 2, 9, 1, 'SIGNUP:1:4', '报名活动3'),
(1, 3, 2, 'CHECKIN', 1, 5, 14, 1, 'CHECKIN:1:3', '活动1签到'),
(1, 4, 1, 'SIGNUP', 2, 2, 2, 1, 'SIGNUP:1:2', '报名活动1'),
(1, 4, 2, 'CHECKIN', 2, 5, 7, 1, 'CHECKIN:1:5', '活动3迟到签到'),
(1, 5, 1, 'SIGNUP', 3, 2, 2, 1, 'SIGNUP:1:3', '报名活动1'),
(1, 5, 2, 'CHECKIN', 1, 5, 7, 1, 'CHECKIN:1:6', '活动1签到');

-- 勋章
INSERT INTO badge (id, club_id, badge_name, icon, condition_desc, condition_type) VALUES
(1, 1, '首签达人', '/icons/badge_first.png', '完成首次签到', 'FIRST_CHECKIN'),
(2, 1, '连续出勤5次', '/icons/badge_streak5.png', '连续5次出勤', 'STREAK5'),
(3, 1, '月度全勤', '/icons/badge_monthly.png', '单月全部活动出勤', 'MONTHLY_FULL');

-- 成员勋章
INSERT INTO member_badge (club_id, user_id, badge_id, grant_time) VALUES
(1, 3, 1, @now),
(1, 4, 1, @now);

-- 相册
INSERT INTO album (id, club_id, activity_id, title, intro, visible, create_by) VALUES
(1, 1, 3, '上周五例跑精彩瞬间', '晨曦跑团第23期例跑，感谢大家风雨无阻！', 1, 2);

-- 相册照片
INSERT INTO album_photo (album_id, club_id, url, sort, uploader_id) VALUES
(1, 1, '/upload/club1/act3/photo1.jpg', 1, 2),
(1, 1, '/upload/club1/act3/photo2.jpg', 2, 2),
(1, 1, '/upload/club1/act3/photo3.jpg', 3, 2);

-- 公告
INSERT INTO notice (club_id, title, content, top_flag, visible, status, publish_time, create_by) VALUES
(1, '晨曦跑团11月月度之星评选开始', '本月积分排名前三位将获得月度之星称号与精美奖品，快来打卡吧！', 1, 1, 1, @now, 2),
(1, '天气转凉，晨跑注意保暖', '近期昼夜温差大，请各位跑友做好热身，注意保暖防寒。', 0, 1, 1, @now, 2);

-- 站内消息
INSERT INTO sys_message (receiver_id, club_id, msg_type, title, content, biz_id, is_read) VALUES
(3, 1, 'SIGNUP_OK', '报名成功', '您已成功报名「周三滨海步道例跑10公里」。', 1, 0),
(3, 1, 'PAY_REMIND', '会费缴纳提醒', '您有一笔30元月度会费待缴纳。', 1, 1),
(4, 1, 'SIGNUP_OK', '报名成功', '您已成功报名「周三滨海步道例跑10公里」。', 1, 0);

-- 活动统计汇总(活动3已结束)
INSERT INTO stat_activity (activity_id, club_id, signup_count, checkin_count, late_count, absent_count, cancel_count, checkin_rate) VALUES
(3, 1, 3, 2, 1, 1, 0, 66.67);

