// 统一的数据展示与状态文案工具（仅做格式化，不改变业务含义）

export function formatMoney(value) {
  if (value === null || value === undefined || value === '') return '—'
  const n = Number(value)
  if (!Number.isFinite(n)) return '—'
  return `¥${n.toFixed(2)}`
}

export function formatDateTime(value, withSeconds = false) {
  if (!value) return '—'
  const s = String(value).replace('T', ' ')
  return withSeconds ? s.slice(0, 19) : s.slice(0, 16)
}

export function formatDate(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 10)
}

/** 后端统计接口的比率已按百分数返回（如 83.33 表示 83.33%） */
export function formatRate(value) {
  if (value === null || value === undefined || value === '') return '—'
  const n = Number(value)
  if (!Number.isFinite(n)) return '—'
  return `${n.toFixed(1)}%`
}

export function rateNumber(value) {
  const n = Number(value)
  if (!Number.isFinite(n)) return 0
  return Math.max(0, Math.min(100, n))
}

export const ACTIVITY_STATUS = {
  0: { text: '草稿', type: 'info' },
  1: { text: '待审核', type: 'warning' },
  2: { text: '报名中', type: 'success' },
  3: { text: '报名截止', type: 'primary' },
  4: { text: '进行中', type: 'primary' },
  5: { text: '已结束', type: 'info' },
  6: { text: '已取消', type: 'info' },
  7: { text: '审核驳回', type: 'danger' }
}
export function activityStatus(s) {
  return ACTIVITY_STATUS[s] || { text: '未知状态', type: 'info' }
}

export const ACTIVITY_TYPE = { 1: '例跑', 2: '周末拉练', 3: '赛事陪跑' }
export function activityType(code) {
  return ACTIVITY_TYPE[code] || '其他活动'
}

export const BILL_STATUS = {
  0: { text: '待缴', type: 'danger' },
  1: { text: '部分缴纳', type: 'warning' },
  2: { text: '已缴清', type: 'success' },
  3: { text: '已退费', type: 'info' },
  4: { text: '已关闭', type: 'info' },
  5: { text: '已逾期', type: 'danger' }
}
export function billStatus(s) {
  return BILL_STATUS[s] || { text: '未知状态', type: 'info' }
}

export const SIGNUP_STATUS = {
  0: { text: '已取消', type: 'info' },
  1: { text: '已报名', type: 'primary' },
  2: { text: '已签到', type: 'success' },
  3: { text: '缺席', type: 'warning' },
  4: { text: '活动取消', type: 'info' }
}
export function signupStatus(s) {
  return SIGNUP_STATUS[s] || { text: '未知状态', type: 'info' }
}

export const CHECKIN_STATUS = {
  0: { text: '未签到', type: 'info' },
  1: { text: '正常', type: 'success' },
  2: { text: '迟到', type: 'warning' },
  3: { text: '异常待复核', type: 'danger' },
  4: { text: '无效', type: 'info' }
}
export function checkinStatus(s) {
  return CHECKIN_STATUS[s] || { text: '未知状态', type: 'info' }
}

export const CLUB_ROLE = { 1: '团长', 2: '管理员', 3: '普通成员' }
export function clubRoleLabel(role) {
  return CLUB_ROLE[role] || '普通成员'
}

export const POINT_BIZ = {
  SIGNUP: '报名奖励',
  CHECKIN: '签到奖励',
  STREAK: '连续签到',
  MANUAL: '手动调整'
}
export function pointBizLabel(bizType) {
  return POINT_BIZ[bizType] || bizType || '积分变动'
}

export const POINT_SOURCE = { 1: '自动发放', 2: '手动调整', 3: '补签奖励', 4: '冲正' }
export function pointSourceLabel(source) {
  return POINT_SOURCE[source] || '系统记录'
}

export const ROLE_LABEL = {
  ADMIN: '平台管理员',
  CAPTAIN: '跑团团长',
  CLUB_ADMIN: '跑团管理员',
  RUNNER: '普通跑友'
}
export function roleLabel(role) {
  return ROLE_LABEL[role] || role
}

export const FEE_ITEM_TYPE = { 1: '会费', 2: '活动报名费', 3: '其他' }
export function feeItemTypeLabel(t) {
  return FEE_ITEM_TYPE[t] || '其他'
}

export const NOTICE_VISIBLE = { 1: '本团可见', 2: '公开' }
