import request from '@/utils/request'

// ===== 签到码 =====
export function generateCheckinCode(activityId, customCode) {
  return request({ url: `/activities/${activityId}/checkin-code`, method: 'post', params: { customCode } })
}
// ===== 扫码签到 =====
export function checkin(data) {
  return request({ url: '/checkin', method: 'post', data })
}
// ===== 我的签到状态 =====
export function myCheckinStatus(activityId) {
  return request({ url: `/activities/${activityId}/checkin-status`, method: 'get' })
}
// ===== 签到名单 =====
export function pageCheckins(activityId, params) {
  return request({ url: `/activities/${activityId}/checkins`, method: 'get', params })
}
// ===== 补签 =====
export function supplement(activityId, data) {
  return request({ url: `/activities/${activityId}/checkins/supplement`, method: 'post', data })
}
// ===== 签到日志 =====
export function pageCheckinLogs(activityId, params) {
  return request({ url: `/activities/${activityId}/checkin-logs`, method: 'get', params })
}
