import request from '@/utils/request'

// 登录
export function login(data) {
  return request({
    url: '/auth/login',
    method: 'post',
    data
  })
}

// 注册
export function register(data) {
  return request({
    url: '/auth/register',
    method: 'post',
    data
  })
}

// 个人中心信息
export function getProfile() {
  return request({
    url: '/profile',
    method: 'get'
  })
}

// 用户分页（管理员）
export function pageUsers(params) {
  return request({
    url: '/users',
    method: 'get',
    params
  })
}

// 重置用户密码（管理员）
export function resetPassword(id, newPassword) {
  return request({
    url: `/users/${id}/password`,
    method: 'put',
    params: { newPassword }
  })
}
