import axios from 'axios'
import { ElMessage } from 'element-plus'
import type { R } from '@/types'
import { useUserStore } from '@/stores/user'

const instance = axios.create({
  baseURL: '/api',
  timeout: 30000
})

instance.interceptors.request.use(config => {
  const userStore = useUserStore()
  if (userStore.token) {
    config.headers.Authorization = `Bearer ${userStore.token}`
  }
  return config
})

instance.interceptors.response.use(
  response => {
    const r = response.data as R<any>
    if (r.code === 200) return r.data
    handleBizError(r.code, r.msg)
    return Promise.reject(r)
  },
  error => {
    if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请稍后重试')
    } else if (error.response?.status === 401) {
      const userStore = useUserStore()
      userStore.logout()
      ElMessage.error('登录已过期，请重新登录')
    } else if (error.response?.status === 403) {
      ElMessage.error('无权限访问')
    } else if (error.response?.status >= 500) {
      ElMessage.error('服务异常，请稍后重试')
    } else if (!error.response) {
      ElMessage.error('网络连接失败，请检查网络')
    }
    return Promise.reject(error)
  }
)

function handleBizError(code: number, msg: string) {
  switch (code) {
    case 401: {
      const userStore = useUserStore()
      userStore.logout()
      ElMessage.error(msg || '登录已过期')
      break
    }
    case 403:
      ElMessage.error(msg || '无权限')
      break
    case 404:
      ElMessage.warning(msg || '数据不存在')
      break
    case 409:
      ElMessage.warning(msg || '操作冲突')
      break
    case 422:
      ElMessage.error(msg || '参数错误')
      break
    default:
      ElMessage.error(msg || '操作失败')
  }
}

export default instance