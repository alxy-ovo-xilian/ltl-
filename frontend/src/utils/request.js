import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import router from '@/router'

// 创建 axios 实例
const service = axios.create({
  baseURL: '/api/v1',
  timeout: 15000
})

// 请求拦截器：附带 token
service.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers['Authorization'] = `Bearer ${userStore.token}`
    }
    // 当前跑团上下文（多跑团）
    if (userStore.currentClubId) {
      config.headers['X-Club-Id'] = userStore.currentClubId
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 响应拦截器：统一处理 code / 401 / 403
service.interceptors.response.use(
  (response) => {
    const res = response.data
    // 统一返回结构 { code, message, data }
    if (res.code === 0) {
      return res
    }
    // 业务失败：弹提示，抛出
    ElMessage.error(res.message || '请求失败')
    return Promise.reject(new Error(res.message || 'Error'))
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) {
      // 未登录/令牌失效 → 跳登录
      const userStore = useUserStore()
      userStore.logout()
      ElMessage.error('登录已过期，请重新登录')
      if (router.currentRoute.value.path !== '/login') {
        router.push('/login')
      }
    } else if (status === 403) {
      ElMessage.error('无权限访问')
    } else {
      ElMessage.error(error.response?.data?.message || error.message || '网络异常')
    }
    return Promise.reject(error)
  }
)

export default service
