import request from '@/utils/request'

// ===== 统计 =====
export function activityStats(clubId) {
  return request({ url: `/clubs/${clubId}/stats/activities`, method: 'get' })
}
export function memberStats(clubId) {
  return request({ url: `/clubs/${clubId}/stats/members`, method: 'get' })
}
export function clubStats(clubId) {
  return request({ url: `/clubs/${clubId}/stats/club`, method: 'get' })
}
export function dashboard() {
  return request({ url: '/admin/dashboard', method: 'get' })
}
export function activityStatsDetail(activityId) {
  return request({ url: `/activities/${activityId}/stats/detail`, method: 'get' })
}
