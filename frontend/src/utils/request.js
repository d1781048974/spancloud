import axios from 'axios'
import { ElMessage } from 'element-plus'

// 创建 Axios 实例，配置后端基础地址
const request = axios.create({
  baseURL: 'http://localhost:8080',
  timeout: 30000
})

// ===== 请求拦截器：自动带 Token =====
request.interceptors.request.use(
  config => {
    // 从 localStorage 取 Token，加到请求头
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

// ===== 响应拦截器：统一错误处理 =====
request.interceptors.response.use(
  response => {
    // 后端返回的 Result 格式：{ code: 200, msg: "...", data: ... }
    const res = response.data
    if (res.code !== 200) {
      ElMessage.error(res.msg || '请求失败')
      return Promise.reject(new Error(res.msg))
    }
    return res
  },
  error => {
    ElMessage.error('网络错误，请检查后端是否启动')
    return Promise.reject(error)
  }
)

export default request
