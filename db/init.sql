-- ============================================================
-- 路跑社群活动组织与签到管理系统  数据库建表脚本 init.sql
-- MySQL 8.0 / InnoDB / utf8mb4
-- 依据《模块化设计说明》M1-M8 与《制作流程》阶段1 四批建表顺序
-- 约定：
--   主键 id BIGINT UNSIGNED AUTO_INCREMENT
--   公共字段 create_time / update_time / deleted(0正常 1删除)
--   金额 DECIMAL(10,2)；时间东八区 DATETIME
--   关键业务表带唯一约束(按业务键)防止重复/超卖依赖事务+唯一索引
-- ============================================================

DROP DATABASE IF EXISTS runclub;
CREATE DATABASE runclub DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE runclub;

-- ============================================================
-- 第一批  权限与组织
-- 用户、角色、权限、用户角色、字典、跑团、跑团成员、入团申请、配速组
-- ============================================================

-- 用户表
CREATE TABLE sys_user (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    username     VARCHAR(50)  NOT NULL COMMENT '登录名',
    credential     VARCHAR(100) NOT NULL COMMENT '密码(BCrypt不可逆)',
    nickname     VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    avatar       VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
    phone        VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    gender       TINYINT      DEFAULT 0 COMMENT '性别 0未知 1男 2女',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 1正常 0禁用 2注销',
    token_version INT         NOT NULL DEFAULT 0 COMMENT '令牌版本号(改密/禁用后旧token失效)',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username, deleted),
    UNIQUE KEY uk_phone (phone, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 角色表
CREATE TABLE sys_role (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    role_code   VARCHAR(50)  NOT NULL COMMENT '角色编码 ADMIN/CAPTAIN/CLUB_ADMIN/RUNNER',
    role_name   VARCHAR(50)  NOT NULL COMMENT '角色名称',
    remark      VARCHAR(255) DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 权限(菜单/按钮/接口)表
CREATE TABLE sys_permission (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    parent_id   BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '父权限id 0为根',
    perm_code   VARCHAR(100) NOT NULL COMMENT '权限编码',
    perm_name   VARCHAR(100) NOT NULL COMMENT '权限名称',
    perm_type   TINYINT NOT NULL DEFAULT 1 COMMENT '类型 1菜单 2按钮 3接口',
    path        VARCHAR(255) DEFAULT NULL COMMENT '前端路由或接口路径',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_perm_code (perm_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

-- 用户-角色关联(平台角色)
CREATE TABLE sys_user_role (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    user_id     BIGINT UNSIGNED NOT NULL,
    role_id     BIGINT UNSIGNED NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联';

-- 角色-权限关联
CREATE TABLE sys_role_permission (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    role_id       BIGINT UNSIGNED NOT NULL,
    permission_id BIGINT UNSIGNED NOT NULL,
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_perm (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联';

-- 字典类型
CREATE TABLE sys_dict_type (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    dict_code   VARCHAR(50) NOT NULL COMMENT '字典编码',
    dict_name   VARCHAR(50) NOT NULL COMMENT '字典名称',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_dict_code (dict_code, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典类型';

-- 字典项
CREATE TABLE sys_dict_item (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    dict_code   VARCHAR(50) NOT NULL COMMENT '所属字典编码',
    item_value  VARCHAR(50) NOT NULL COMMENT '字典值',
    item_label  VARCHAR(100) NOT NULL COMMENT '显示文本',
    sort        INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_dict_code (dict_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典项';

-- 跑团
CREATE TABLE club (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    name           VARCHAR(100) NOT NULL COMMENT '跑团名称',
    logo           VARCHAR(255) DEFAULT NULL COMMENT 'Logo',
    intro          VARCHAR(1000) DEFAULT NULL COMMENT '简介',
    city           VARCHAR(50)  DEFAULT NULL COMMENT '所在城市',
    usual_place    VARCHAR(255) DEFAULT NULL COMMENT '常跑地点',
    contact        VARCHAR(100) DEFAULT NULL COMMENT '联系方式',
    join_type      TINYINT NOT NULL DEFAULT 1 COMMENT '加入方式 1申请审核 2邀请码',
    invite_code    VARCHAR(50) DEFAULT NULL COMMENT '邀请码(join_type=2时)',
    owner_id       BIGINT UNSIGNED DEFAULT NULL COMMENT '团长用户id',
    audit_status   TINYINT NOT NULL DEFAULT 0 COMMENT '入驻审核 0待审 1通过 2驳回',
    audit_reason   VARCHAR(255) DEFAULT NULL COMMENT '审核意见',
    create_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted        TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_owner (owner_id),
    KEY idx_audit (audit_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='跑团';

-- 配速组
CREATE TABLE club_group (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id      BIGINT UNSIGNED NOT NULL,
    group_name   VARCHAR(50) NOT NULL COMMENT '组名 如600配速组',
    pace_min     INT DEFAULT NULL COMMENT '配速区间下限(秒/公里)',
    pace_max     INT DEFAULT NULL COMMENT '配速区间上限(秒/公里)',
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_club (club_id),
    UNIQUE KEY uk_club_group (club_id, group_name, deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配速组';

-- 跑团成员(用户与跑团的关系, 跑团内身份)
CREATE TABLE club_member (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id      BIGINT UNSIGNED NOT NULL,
    user_id      BIGINT UNSIGNED NOT NULL,
    club_role    TINYINT NOT NULL DEFAULT 3 COMMENT '团内身份 1团长 2管理员 3普通成员',
    group_id     BIGINT UNSIGNED DEFAULT NULL COMMENT '所属配速组 空为未分组',
    status       TINYINT NOT NULL DEFAULT 1 COMMENT '成员状态 1正常 0已退出 2已移除',
    join_time    DATETIME DEFAULT NULL COMMENT '加入时间',
    -- 成员档案
    birthday     DATE DEFAULT NULL,
    run_age      INT DEFAULT NULL COMMENT '跑龄(年)',
    best_half    VARCHAR(20) DEFAULT NULL COMMENT '半马最好成绩',
    best_full    VARCHAR(20) DEFAULT NULL COMMENT '全马最好成绩',
    emergency_name  VARCHAR(50) DEFAULT NULL COMMENT '紧急联系人',
    emergency_phone VARCHAR(20) DEFAULT NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_club_user (club_id, user_id),
    KEY idx_club (club_id),
    KEY idx_user (user_id),
    KEY idx_group (group_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='跑团成员(含档案)';

-- 入团申请
CREATE TABLE club_join_apply (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id      BIGINT UNSIGNED NOT NULL,
    user_id      BIGINT UNSIGNED NOT NULL,
    apply_remark VARCHAR(255) DEFAULT NULL COMMENT '申请说明',
    status       TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0待审核 1通过 2拒绝 3已取消',
    audit_remark VARCHAR(255) DEFAULT NULL COMMENT '审核意见',
    auditor_id   BIGINT UNSIGNED DEFAULT NULL COMMENT '审核人',
    audit_time   DATETIME DEFAULT NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_club (club_id),
    KEY idx_user (user_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='入团申请';

-- ============================================================
-- 第二批  活动与报名
-- 活动、活动分组、报名、候补、活动变更日志
-- ============================================================

-- 活动
CREATE TABLE activity (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id         BIGINT UNSIGNED NOT NULL,
    type_code       VARCHAR(50) NOT NULL COMMENT '活动类型字典(例跑/拉练/陪跑)',
    title           VARCHAR(100) NOT NULL COMMENT '活动标题',
    cover           VARCHAR(255) DEFAULT NULL COMMENT '封面',
    start_time      DATETIME NOT NULL COMMENT '开始时间',
    end_time        DATETIME NOT NULL COMMENT '结束时间',
    sign_deadline   DATETIME NOT NULL COMMENT '报名截止时间(不晚于start)',
    place_name      VARCHAR(255) DEFAULT NULL COMMENT '集合地点名称',
    longitude       DECIMAL(10,6) DEFAULT NULL COMMENT '经度',
    latitude        DECIMAL(10,6) DEFAULT NULL COMMENT '纬度',
    quota           INT NOT NULL DEFAULT 0 COMMENT '总名额',
    enrolled_count  INT NOT NULL DEFAULT 0 COMMENT '已报名数(条件更新控制)',
    fee_amount      DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '报名费',
    point_rule_ver  VARCHAR(50) DEFAULT NULL COMMENT '关联积分规则版本快照',
    sign_window_before INT NOT NULL DEFAULT 30 COMMENT '签到窗口-开始前(分钟)',
    sign_window_after  INT NOT NULL DEFAULT 30 COMMENT '签到窗口-开始后(分钟)',
    description     TEXT DEFAULT NULL COMMENT '活动说明',
    notice          TEXT DEFAULT NULL COMMENT '报名须知',
    status          TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0草稿 1待审核 2报名中 3报名截止 4进行中 5已结束 6已取消 7审核驳回',
    audit_remark    VARCHAR(255) DEFAULT NULL COMMENT '审核意见',
    version         INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    create_by       BIGINT UNSIGNED DEFAULT NULL COMMENT '创建人(团长)',
    create_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_club (club_id),
    KEY idx_status (status),
    KEY idx_start (start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动';

-- 活动分组(按配速组设名额与快照)
CREATE TABLE activity_group (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    activity_id  BIGINT UNSIGNED NOT NULL,
    group_id     BIGINT UNSIGNED DEFAULT NULL COMMENT '配速组id',
    group_name   VARCHAR(50) NOT NULL COMMENT '分组名称快照',
    quota        INT NOT NULL DEFAULT 0 COMMENT '该组名额',
    enrolled_count INT NOT NULL DEFAULT 0 COMMENT '该组已报名数',
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_activity (activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动分组';

-- 报名
CREATE TABLE activity_signup (
    id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    activity_id    BIGINT UNSIGNED NOT NULL,
    club_id        BIGINT UNSIGNED NOT NULL,
    user_id        BIGINT UNSIGNED NOT NULL,
    group_id       BIGINT UNSIGNED DEFAULT NULL COMMENT '报名所选配速组',
    group_name     VARCHAR(50) DEFAULT NULL COMMENT '分组名称快照',
    emergency_name VARCHAR(50) DEFAULT NULL COMMENT '紧急联系人',
    emergency_phone VARCHAR(20) DEFAULT NULL,
    health_promise TINYINT NOT NULL DEFAULT 1 COMMENT '健康承诺 1已确认',
    fee_amount     DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '应缴费用快照',
    point_rule_ver VARCHAR(50) DEFAULT NULL COMMENT '积分规则版本快照',
    status         TINYINT NOT NULL DEFAULT 1 COMMENT '状态 0已取消 1已报名 2已签到 3缺席 4活动取消',
    source         TINYINT NOT NULL DEFAULT 1 COMMENT '来源 1自助报名 2代报名',
    create_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted        TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_activity_user (activity_id, user_id),
    KEY idx_activity (activity_id),
    KEY idx_user (user_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报名';

-- 候补记录
CREATE TABLE activity_waitlist (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    activity_id BIGINT UNSIGNED NOT NULL,
    user_id     BIGINT UNSIGNED NOT NULL,
    group_id    BIGINT UNSIGNED DEFAULT NULL,
    seq         INT NOT NULL DEFAULT 0 COMMENT '候补顺序',
    status      TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0候补中 1已递补 2已取消 3手动录取',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_activity_user (activity_id, user_id),
    KEY idx_activity_seq (activity_id, seq)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='候补记录';

-- 活动变更日志
CREATE TABLE activity_change_log (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    activity_id  BIGINT UNSIGNED NOT NULL,
    change_type  VARCHAR(50) NOT NULL COMMENT '变更类型 时间/地点/名额/取消等',
    before_value VARCHAR(500) DEFAULT NULL,
    after_value  VARCHAR(500) DEFAULT NULL,
    operator_id  BIGINT UNSIGNED DEFAULT NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_activity (activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动变更日志';

-- ============================================================
-- 第三批  签到与费用
-- 签到码、签到记录、签到日志、收费项目、收费标准、应收账单、支付订单、退费记录
-- ============================================================

-- 签到码
CREATE TABLE checkin_code (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    activity_id BIGINT UNSIGNED NOT NULL,
    code_token  VARCHAR(128) NOT NULL COMMENT '随机令牌(非自增)',
    token_hash  VARCHAR(255) NOT NULL COMMENT '令牌摘要',
    expire_time DATETIME NOT NULL COMMENT '过期时间',
    status      TINYINT NOT NULL DEFAULT 1 COMMENT '状态 1有效 0失效',
    create_by   BIGINT UNSIGNED DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_activity (activity_id),
    KEY idx_token (code_token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='签到码';

-- 签到记录(有效签到, 活动+用户唯一)
CREATE TABLE checkin_record (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    activity_id BIGINT UNSIGNED NOT NULL,
    user_id     BIGINT UNSIGNED NOT NULL,
    signup_id   BIGINT UNSIGNED DEFAULT NULL COMMENT '关联报名',
    checkin_time DATETIME DEFAULT NULL COMMENT '签到时间',
    status      TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0未签到 1正常 2迟到 3异常待复核 4无效',
    source      TINYINT NOT NULL DEFAULT 1 COMMENT '来源 1扫码 2补签',
    longitude   DECIMAL(10,6) DEFAULT NULL,
    latitude    DECIMAL(10,6) DEFAULT NULL,
    distance    INT DEFAULT NULL COMMENT '距集合点(米)',
    device_id   VARCHAR(128) DEFAULT NULL,
    remark      VARCHAR(255) DEFAULT NULL COMMENT '补签理由/复核说明',
    operator_id BIGINT UNSIGNED DEFAULT NULL COMMENT '补签/复核操作人',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_activity_user (activity_id, user_id),
    KEY idx_activity (activity_id),
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='签到记录';

-- 签到日志(流水, 允许重复失败记录)
CREATE TABLE checkin_log (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    activity_id BIGINT UNSIGNED NOT NULL,
    user_id     BIGINT UNSIGNED DEFAULT NULL,
    token_digest VARCHAR(255) DEFAULT NULL COMMENT '令牌摘要',
    result      TINYINT NOT NULL COMMENT '结果 1成功 2迟到 3未报名 4窗口未开始 5窗口已结束 6重复签到 7定位异常',
    result_msg  VARCHAR(255) DEFAULT NULL,
    ip          VARCHAR(50) DEFAULT NULL,
    device_id   VARCHAR(128) DEFAULT NULL,
    longitude   DECIMAL(10,6) DEFAULT NULL,
    latitude    DECIMAL(10,6) DEFAULT NULL,
    distance    INT DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_activity (activity_id),
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='签到日志';

-- 收费项目
CREATE TABLE fee_item (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id     BIGINT UNSIGNED NOT NULL,
    item_name   VARCHAR(100) NOT NULL COMMENT '收费项目名称',
    item_type   TINYINT NOT NULL DEFAULT 1 COMMENT '类型 1会费 2活动报名费 3其他',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_club (club_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收费项目';

-- 收费标准
CREATE TABLE fee_standard (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    item_id     BIGINT UNSIGNED NOT NULL COMMENT '收费项目id',
    club_id     BIGINT UNSIGNED NOT NULL,
    amount      DECIMAL(10,2) NOT NULL COMMENT '金额',
    period      TINYINT DEFAULT NULL COMMENT '周期 1月 2季 3年(会费)',
    apply_scope TINYINT NOT NULL DEFAULT 1 COMMENT '适用范围 1全团 2指定分组 3指定成员',
    apply_ref   VARCHAR(255) DEFAULT NULL COMMENT '范围引用(分组id/成员id列表)',
    effect_time DATETIME DEFAULT NULL COMMENT '生效时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_item (item_id),
    KEY idx_club (club_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收费标准';

-- 应收账单
CREATE TABLE fee_bill (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id      BIGINT UNSIGNED NOT NULL,
    item_id      BIGINT UNSIGNED DEFAULT NULL COMMENT '收费项目',
    activity_id  BIGINT UNSIGNED DEFAULT NULL COMMENT '关联活动(活动费)',
    signup_id    BIGINT UNSIGNED DEFAULT NULL COMMENT '关联报名',
    user_id      BIGINT UNSIGNED NOT NULL COMMENT '应缴人',
    period_key   VARCHAR(50) DEFAULT NULL COMMENT '会费周期键 如2026-11, 用于唯一',
    amount       DECIMAL(10,2) NOT NULL COMMENT '应缴金额',
    paid_amount  DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '已缴金额',
    status       TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0待缴 1部分缴纳 2已缴 3已退 4已关闭 5逾期',
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_signup_bill (signup_id, deleted),
    UNIQUE KEY uk_period_bill (club_id, item_id, user_id, period_key, deleted),
    KEY idx_user (user_id),
    KEY idx_club (club_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应收账单';

-- 支付订单
CREATE TABLE pay_order (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    order_no     VARCHAR(64) NOT NULL COMMENT '商户订单号(唯一)',
    bill_id      BIGINT UNSIGNED NOT NULL,
    user_id      BIGINT UNSIGNED NOT NULL,
    amount       DECIMAL(10,2) NOT NULL COMMENT '支付金额',
    pay_channel  TINYINT NOT NULL DEFAULT 1 COMMENT '1模拟支付 2微信 3支付宝 4线下登记',
    status       TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0待支付 1已支付 2已关闭 3退款中 4已退款',
    pay_time     DATETIME DEFAULT NULL,
    out_trade_no VARCHAR(64) DEFAULT NULL COMMENT '第三方交易号',
    operator_id  BIGINT UNSIGNED DEFAULT NULL COMMENT '线下收款人',
    remark       VARCHAR(255) DEFAULT NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_bill (bill_id),
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付订单';

-- 退费记录
CREATE TABLE fee_refund (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    bill_id     BIGINT UNSIGNED NOT NULL,
    order_id    BIGINT UNSIGNED DEFAULT NULL COMMENT '关联原支付订单',
    user_id     BIGINT UNSIGNED NOT NULL,
    amount      DECIMAL(10,2) NOT NULL COMMENT '退费金额',
    reason      VARCHAR(255) DEFAULT NULL,
    status      TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0申请中 1已通过 2已驳回 3已退',
    auditor_id  BIGINT UNSIGNED DEFAULT NULL,
    audit_time  DATETIME DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_bill (bill_id),
    KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退费记录';

-- ============================================================
-- 第四批  积分与内容
-- 积分规则、积分流水、积分账户、勋章、成员勋章、相册、相册照片、公告、站内消息
-- ============================================================

-- 积分规则
CREATE TABLE point_rule (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id     BIGINT UNSIGNED NOT NULL,
    rule_code   VARCHAR(50) NOT NULL COMMENT '规则编码 SIGNUP/CHECKIN/STREAK/MANUAL',
    rule_name   VARCHAR(100) NOT NULL,
    points      INT NOT NULL COMMENT '分值(可正负)',
    daily_limit INT DEFAULT NULL COMMENT '每日上限',
    single_limit INT DEFAULT NULL COMMENT '单次上限',
    version     VARCHAR(50) NOT NULL DEFAULT 'v1' COMMENT '规则版本',
    effect_time DATETIME DEFAULT NULL COMMENT '生效时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_club (club_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分规则';

-- 积分流水(事实来源)
CREATE TABLE point_log (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id       BIGINT UNSIGNED NOT NULL,
    user_id       BIGINT UNSIGNED NOT NULL,
    rule_id       BIGINT UNSIGNED DEFAULT NULL,
    biz_type      VARCHAR(50) NOT NULL COMMENT '业务类型 SIGNUP/CHECKIN/STREAK/MANUAL',
    biz_id        BIGINT UNSIGNED DEFAULT NULL COMMENT '业务编号(报名id/签到id等)',
    change_value  INT NOT NULL COMMENT '变动值(正为收入 负为支出)',
    balance_after INT NOT NULL COMMENT '变动后余额',
    source        TINYINT NOT NULL DEFAULT 1 COMMENT '来源 1自动 2手动 3补签 4系统冲正',
    idempotent_key VARCHAR(200) NOT NULL COMMENT '幂等键 用户+规则+业务类型+业务编号',
    operator_id   BIGINT UNSIGNED DEFAULT NULL,
    remark        VARCHAR(255) DEFAULT NULL,
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_idempotent (idempotent_key),
    KEY idx_user (user_id),
    KEY idx_club (club_id),
    KEY idx_biz (biz_type, biz_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分流水';

-- 积分账户(汇总余额)
CREATE TABLE point_account (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id     BIGINT UNSIGNED NOT NULL,
    user_id     BIGINT UNSIGNED NOT NULL,
    total_point INT NOT NULL DEFAULT 0 COMMENT '累计积分(等级依据)',
    balance     INT NOT NULL DEFAULT 0 COMMENT '当前可用余额',
    version     INT NOT NULL DEFAULT 0 COMMENT '乐观锁',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_club_user (club_id, user_id),
    KEY idx_club (club_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='积分账户';

-- 勋章
CREATE TABLE badge (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id      BIGINT UNSIGNED NOT NULL,
    badge_name   VARCHAR(100) NOT NULL,
    icon         VARCHAR(255) DEFAULT NULL,
    condition_desc VARCHAR(255) DEFAULT NULL COMMENT '获得条件描述',
    condition_type VARCHAR(50) DEFAULT NULL COMMENT '条件类型 FIRST_CHECKIN/STREAK5/MONTHLY_FULL等',
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted      TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_club (club_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='勋章';

-- 成员勋章
CREATE TABLE member_badge (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id     BIGINT UNSIGNED NOT NULL,
    user_id     BIGINT UNSIGNED NOT NULL,
    badge_id    BIGINT UNSIGNED NOT NULL,
    grant_time  DATETIME DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_badge (user_id, badge_id),
    KEY idx_club (club_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='成员勋章';

-- 相册
CREATE TABLE album (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id     BIGINT UNSIGNED NOT NULL,
    activity_id BIGINT UNSIGNED NOT NULL COMMENT '关联本团活动',
    title       VARCHAR(100) NOT NULL,
    intro       VARCHAR(500) DEFAULT NULL,
    cover       VARCHAR(255) DEFAULT NULL,
    visible     TINYINT NOT NULL DEFAULT 0 COMMENT '是否公开 0活动结束前不展示 1展示',
    create_by   BIGINT UNSIGNED DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_club (club_id),
    KEY idx_activity (activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='相册';

-- 相册照片
CREATE TABLE album_photo (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    album_id    BIGINT UNSIGNED NOT NULL,
    club_id     BIGINT UNSIGNED NOT NULL,
    url         VARCHAR(255) NOT NULL COMMENT '图片存储路径/URL',
    sort        INT NOT NULL DEFAULT 0,
    uploader_id BIGINT UNSIGNED DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_album (album_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='相册照片';

-- 公告
CREATE TABLE notice (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    club_id     BIGINT UNSIGNED NOT NULL,
    title       VARCHAR(150) NOT NULL,
    content     MEDIUMTEXT COMMENT '富文本(需XSS过滤)',
    cover       VARCHAR(255) DEFAULT NULL,
    top_flag    TINYINT NOT NULL DEFAULT 0 COMMENT '是否置顶',
    visible     TINYINT NOT NULL DEFAULT 1 COMMENT '可见范围 1本团 2公开',
    status      TINYINT NOT NULL DEFAULT 1 COMMENT '状态 1已发布 0已撤回',
    publish_time DATETIME DEFAULT NULL,
    create_by   BIGINT UNSIGNED DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_club (club_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公告';

-- 站内消息
CREATE TABLE sys_message (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    receiver_id BIGINT UNSIGNED NOT NULL COMMENT '接收人',
    club_id     BIGINT UNSIGNED DEFAULT NULL,
    msg_type    VARCHAR(50) NOT NULL COMMENT '类型 SIGNUP_OK/CANCEL/WAITLIST/CHANGE/CANCEL_FEE/SIGN_REMIND/PAY_REMIND/REFUND/POINT_LEVEL/BADGE',
    title       VARCHAR(150) NOT NULL,
    content     VARCHAR(1000) DEFAULT NULL,
    biz_id      BIGINT UNSIGNED DEFAULT NULL COMMENT '关联业务id',
    is_read     TINYINT NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
    read_time   DATETIME DEFAULT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_receiver (receiver_id, is_read),
    KEY idx_type (msg_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息';

-- ============================================================
-- 统计汇总表(可选加速, 明细仍是事实来源) —— 归 M5, 非四批强制但预留
-- ============================================================
CREATE TABLE stat_activity (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    activity_id   BIGINT UNSIGNED NOT NULL,
    club_id       BIGINT UNSIGNED NOT NULL,
    signup_count  INT NOT NULL DEFAULT 0 COMMENT '有效报名数',
    checkin_count INT NOT NULL DEFAULT 0 COMMENT '有效签到数',
    late_count    INT NOT NULL DEFAULT 0,
    absent_count  INT NOT NULL DEFAULT 0,
    cancel_count  INT NOT NULL DEFAULT 0,
    checkin_rate  DECIMAL(5,2) DEFAULT NULL COMMENT '签到率%',
    update_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_activity (activity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动统计汇总';
