import request from '@/utils/request'

// ===== 相册 =====
export function createAlbum(activityId, data) {
  return request({ url: `/activities/${activityId}/albums`, method: 'post', data })
}
export function uploadPhoto(albumId, data) {
  return request({ url: `/albums/${albumId}/photos`, method: 'post', data })
}
export function albumDetail(albumId) {
  return request({ url: `/albums/${albumId}`, method: 'get' })
}
export function clubAlbums(clubId) {
  return request({ url: `/clubs/${clubId}/albums`, method: 'get' })
}
export function deleteAlbum(albumId) {
  return request({ url: `/albums/${albumId}`, method: 'delete' })
}
// ===== 公告 =====
export function createNotice(clubId, data) {
  return request({ url: `/clubs/${clubId}/notices`, method: 'post', data })
}
export function listNotices(clubId) {
  return request({ url: `/clubs/${clubId}/notices`, method: 'get' })
}
export function withdrawNotice(id) {
  return request({ url: `/notices/${id}/withdraw`, method: 'put' })
}
export function deleteNotice(id) {
  return request({ url: `/notices/${id}`, method: 'delete' })
}
// ===== 消息 =====
export function pageMessages(params) {
  return request({ url: '/messages', method: 'get', params })
}
export function readMessage(id) {
  return request({ url: `/messages/${id}/read`, method: 'put' })
}
export function readAllMessages() {
  return request({ url: '/messages/read-all', method: 'put' })
}
