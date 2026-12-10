import axios, { AxiosInstance } from 'axios'
import { getAccessToken, getTenantId } from '@/utils/auth'

const agentService: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_AGENT_BASE_URL || '/agent-api',
  timeout: 30000
})

agentService.interceptors.request.use((config) => {
  const token = getAccessToken()
  if (token) {
    config.headers.Authorization = 'Bearer ' + token
  }
  const tenantId = getTenantId()
  if (tenantId) {
    config.headers['tenant-id'] = tenantId
  }
  return config
})

agentService.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const status = error.response?.status
    const detail = error.response?.data?.detail
    let message = '助手暂时不可用，请确认 Agent 服务已启动（默认 8100 端口）'
    if (status === 401) {
      message = '登录失效，请重新登录'
    } else if (typeof detail === 'string' && detail) {
      message = detail
    } else if (error.code === 'ERR_NETWORK' || error.message === 'Network Error') {
      message = '无法连接助手服务，请先启动 agent（端口 8100）'
    }
    return Promise.reject(new Error(message))
  }
)

export default {
  post: async <T = any>(option: { url: string; data?: any }) => {
    return (await agentService.post(option.url, option.data)) as T
  }
}
