# 阶段1 状态机 / E-R 图（源）

> 配套 Word：`阶段1_状态机图.docx`、`阶段1_ER图与主链路校验.docx`（均为 Word 原生可编辑图形）。
> 以下 Mermaid 为同内容文本源。

## 状态机（5 个）

### 1 活动状态机
```mermaid
stateDiagram-v2
    [*] --> 草稿
    草稿 --> 待审核: 提交审核
    待审核 --> 报名中: 审核通过
    待审核 --> 审核驳回: 驳回
    报名中 --> 报名截止: 到达报名截止(定时)
    报名截止 --> 进行中: 到达开始时间(定时)
    进行中 --> 已结束: 到达结束时间(定时)
    报名中 --> 已取消: 团长取消
    报名截止 --> 已取消: 团长取消
```

### 2 报名状态机
```mermaid
stateDiagram-v2
    [*] --> 已报名
    已报名 --> 已签到: 签到成功
    已报名 --> 缺席: 开始后未签到
    已报名 --> 已取消: 截止前自助取消
    已报名 --> 活动取消: 活动取消(批量)
```

### 3 签到状态机
```mermaid
stateDiagram-v2
    [*] --> 未签到
    未签到 --> 正常签到: 窗口内扫码
    未签到 --> 迟到: 晚于开始时间
    未签到 --> 异常待复核: 同设备多账号/定位偏离
    异常待复核 --> 有效: 复核有效
    异常待复核 --> 无效: 复核无效
```

### 4 账单状态机
```mermaid
stateDiagram-v2
    [*] --> 待缴
    待缴 --> 部分缴纳: 部分支付
    部分缴纳 --> 已缴: 缴足
    待缴 --> 已缴: 一次付清
    待缴 --> 逾期: 超期
    部分缴纳 --> 已关闭: 关闭
    已缴 --> 已退: 退费
```

### 5 订单状态机
```mermaid
stateDiagram-v2
    [*] --> 待支付
    待支付 --> 已支付: 支付成功
    待支付 --> 已关闭: 超时/取消
    已支付 --> 退款中: 发起退款
    退款中 --> 已退款: 退款完成
```

> 规则：状态字段只能经服务层方法修改，禁止 Controller/Mapper 直接 setStatus；非法迁移拒绝。

## 核心实体关系（E-R）

```mermaid
erDiagram
    sys_user ||--o{ club_member : 加入
    club ||--o{ club_member : 拥有
    club ||--o{ activity : 发布
    activity ||--o{ activity_signup : 报名
    activity ||--o{ fee_bill : 生成
    activity_signup ||--|| checkin_record : 签到
    fee_bill ||--o{ pay_order : 支付
    checkin_record ||--o{ point_log : 产生
    point_log }o--|| point_account : 汇总
```

## 主链路闭环校验（阶段1 通过条件）

| # | 动作 | 业务表 | 接口 | 状态变化 |
|---|---|---|---|---|
| 1 | 管理员登录 | sys_user、sys_user_role、登录日志 | POST /auth/login | 无状态(写日志) |
| 2 | 审核跑团入驻 | club | PUT /admin/clubs/{id}/audit | club.audit_status 0→1 |
| 3 | 发布/提交活动 | activity、activity_group | POST /activities；…/submit | activity.status 草稿→待审核 |
| 4 | 管理员审核活动 | activity | PUT /admin/activities/{id}/audit | 待审核→报名中 |
| 5 | 跑友报名 | activity_signup、activity、activity_waitlist | POST /activities/{id}/signup | 创建报名；enrolled_count+1；满→候补 |
| 6 | 扫码签到 | checkin_code、checkin_record、checkin_log→point_log | POST /checkin | checkin 0→1/2；signup 已报名→已签到 |
| 7 | 看出勤统计 | stat_activity、activity_signup、checkin_record | GET /activities/{id}/stats/detail | 只读聚合 |

> 结论：主链路每一步都能找到对应表、接口和状态变化，无设计缺口，满足阶段1 交付与通过条件。
