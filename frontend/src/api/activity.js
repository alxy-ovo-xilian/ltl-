import request from '@/utils/request'

// ===== 活动 =====
export function pageActivities(params) {
  return request({ url: '/activities', method: 'get', params })
}
export function getActivity(id) {
  return request({ url: `/activities/${id}`, method: 'get' })
}
export function createActivity(data) {
  return request({ url: '/activities', method: 'post', data })
}
export function updateActivity(id, data) {
  return request({ url: `/activities/${id}`, method: 'put', data })
}
export function submitActivity(id) {
  return request({ url: `/activities/${id}/submit`, method: 'post' })
}
export function auditActivity(id, pass, remark) {
  return request({ url: `/activities/${id}/audit`, method: 'put', params: { pass, remark } })
}
export function cancelActivity(id) {
  return request({ url: `/activities/${id}/cancel`, method: 'post' })
}
export function getActivityGroups(id) {
  return request({ url: `/activities/${id}/groups`, method: 'get' })
}

// ===== 报名 =====
export function signup(activityId, data) {
  return request({ url: `/activities/${activityId}/signup`, method: 'post', data })
}
export function cancelSignup(activityId) {
  return request({ url: `/activities/${activityId}/signup`, method: 'delete' })
}
export function mySignups(params) {
  return request({ url: '/my/signups', method: 'get', params })
}
export function pageSignups(activityId, params) {
  return request({ url: `/activities/${activityId}/signups`, method: 'get', params })
}
export function removeSignup(activityId, userId) {
  return request({ url: `/activities/${activityId}/signups/${userId}`, method: 'delete' })
}
