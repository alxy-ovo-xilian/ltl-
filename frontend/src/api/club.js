import request from '@/utils/request'

// ===== 跑团 =====
export function pageClubs(params) {
  return request({ url: '/clubs', method: 'get', params })
}
export function getClub(id) {
  return request({ url: `/clubs/${id}`, method: 'get' })
}
export function createClub(data) {
  return request({ url: '/clubs', method: 'post', data })
}
export function updateClub(id, data) {
  return request({ url: `/clubs/${id}`, method: 'put', data })
}
export function auditClub(id, pass, reason) {
  return request({ url: `/clubs/${id}/audit`, method: 'put', params: { pass, reason } })
}
export function revokeClub(id, reason) {
  return request({ url: `/clubs/${id}/revoke`, method: 'put', params: { reason } })
}
export function switchJoinAudit(id, joinAudit) {
  return request({ url: `/clubs/${id}/join-audit`, method: 'put', params: { joinAudit } })
}

// ===== 入团 =====
export function applyJoin(clubId, data, params) {
  return request({ url: `/clubs/${clubId}/join-apply`, method: 'post', data, params })
}
export function pageApplies(clubId, params) {
  return request({ url: `/clubs/${clubId}/join-applies`, method: 'get', params })
}
export function auditApply(id, pass, remark) {
  return request({ url: `/join-applies/${id}/audit`, method: 'put', params: { pass, remark } })
}

// ===== 成员 =====
export function pageMembers(clubId, params) {
  return request({ url: `/clubs/${clubId}/members`, method: 'get', params })
}
export function removeMember(clubId, userId) {
  return request({ url: `/clubs/${clubId}/members/${userId}`, method: 'delete' })
}
export function quitClub(clubId) {
  return request({ url: `/clubs/${clubId}/members/me`, method: 'delete' })
}
export function setMemberRole(clubId, userId, clubRole) {
  return request({ url: `/clubs/${clubId}/members/${userId}/role`, method: 'put', params: { clubRole } })
}
export function transferOwner(clubId, toUserId) {
  return request({ url: `/clubs/${clubId}/owner/transfer`, method: 'put', params: { toUserId } })
}

// ===== 分组 =====
export function listGroups(clubId) {
  return request({ url: `/clubs/${clubId}/groups`, method: 'get' })
}
export function createGroup(clubId, data) {
  return request({ url: `/clubs/${clubId}/groups`, method: 'post', data })
}
export function updateGroup(id, data) {
  return request({ url: `/groups/${id}`, method: 'put', data })
}
export function deleteGroup(id) {
  return request({ url: `/groups/${id}`, method: 'delete' })
}
export function assignGroup(id, clubId, userIds) {
  return request({ url: `/groups/${id}/members`, method: 'put', params: { clubId }, data: { userIds } })
}
