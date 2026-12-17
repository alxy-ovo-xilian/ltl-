import request from '@/utils/request'

// ===== 积分 =====
export function listPointRules(clubId) {
  return request({ url: `/clubs/${clubId}/point-rules`, method: 'get' })
}
export function createPointRule(clubId, data) {
  return request({ url: `/clubs/${clubId}/point-rules`, method: 'post', data })
}
export function updatePointRule(id, data) {
  return request({ url: `/point-rules/${id}`, method: 'put', data })
}
export function myPoints() {
  return request({ url: '/my/points', method: 'get' })
}
export function myPointLogs(params) {
  return request({ url: '/my/point-logs', method: 'get', params })
}
export function adjustPoint(clubId, data) {
  return request({ url: `/clubs/${clubId}/points/adjust`, method: 'post', data })
}
export function ranking(clubId, params) {
  return request({ url: `/clubs/${clubId}/ranking`, method: 'get', params })
}
export function listBadges(clubId) {
  return request({ url: `/clubs/${clubId}/badges`, method: 'get' })
}
