import { defineStore } from 'pinia'
import { ref } from 'vue'
import request from '@/utils/request'

/**
 * 用户状态管理
 * 存储：Token、用户信息
 * 方法：登录、注册、退出、获取信息
 */
export const useUserStore = defineStore('user', () => {
  // ===== 状态 =====
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))

  // ===== 登录 =====
  const login = async (username, password) => {
    const res = await request.post('/api/user/login', { username, password })
    token.value = res.data.token
    userInfo.value = res.data
    // 持久化到 localStorage，刷新页面不丢失
    localStorage.setItem('token', res.data.token)
    localStorage.setItem('userInfo', JSON.stringify(res.data))
    return res
  }

  // ===== 注册 =====
  const register = async (username, password, email) => {
    return await request.post('/api/user/register', { username, password, email })
  }

  // ===== 获取用户信息 =====
  const fetchUserInfo = async () => {
    const res = await request.get('/api/user/info')
    userInfo.value = res.data
    localStorage.setItem('userInfo', JSON.stringify(res.data))
  }

  // ===== 退出登录 =====
  const logout = () => {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  // ===== 是否已登录 =====
  const isLoggedIn = () => !!token.value

  return { token, userInfo, login, register, fetchUserInfo, logout, isLoggedIn }
})
