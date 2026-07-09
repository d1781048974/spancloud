<template>
  <div class="page">
    <!-- 左侧品牌区 -->
    <div class="brand">
      <div class="brand-content">
        <div class="brand-icon">
          <svg viewBox="0 0 80 80" width="80" height="80">
            <defs>
              <linearGradient id="cloudGrad" x1="0%" y1="0%" x2="100%" y2="100%">
                <stop offset="0%" style="stop-color:#a78bfa"/>
                <stop offset="100%" style="stop-color:#6366f1"/>
              </linearGradient>
            </defs>
            <path d="M50 28c-1-8-8-14-16-14-7 0-13 5-15 11-7 1-12 7-12 14 0 1 0 2 1 3-1 6 3 12 9 14 1 0 2 1 4 1h32c6 0 10-5 10-11 0-5-3-9-7-10 0-1 1-2 1-3 0-5-3-8-7-10z"
                  fill="url(#cloudGrad)"/>
            <path d="M24 42h28l-8 12H32l-8-12z" fill="url(#cloudGrad)" opacity="0.6"/>
          </svg>
        </div>
        <h1>CloudSpan</h1>
        <p>安全、快速的私有云存储</p>
        <div class="features">
          <div class="feat"><span>📂</span> 文件管理</div>
          <div class="feat"><span>🔗</span> 一键分享</div>
          <div class="feat"><span>🔒</span> 加密传输</div>
        </div>
      </div>
    </div>

    <!-- 右侧登录区 -->
    <div class="form-side">
      <div class="form-card">
        <h2>欢迎回来</h2>
        <p class="desc">登录你的 CloudSpan 账号</p>

        <el-form :model="form" :rules="rules" ref="formRef" @keyup.enter="handleLogin">
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="用户名"
              size="large"
              :prefix-icon="User"
            />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="密码"
              size="large"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              size="large"
              class="submit-btn"
              :loading="loading"
              @click="handleLogin"
            >
              登 录
            </el-button>
          </el-form-item>
        </el-form>

        <div class="bottom">
          还没有账号？<router-link to="/register">立即注册</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, shallowRef } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { User, Lock } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const formRef = ref(null)

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const handleLogin = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await userStore.login(form.username, form.password)
    router.push('/drive')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.page {
  display: flex; height: 100vh; overflow: hidden;
}

/* ========== 左侧品牌 ========== */
.brand {
  width: 42%; background: linear-gradient(135deg, #1e1b4b 0%, #312e81 40%, #4338ca 100%);
  display: flex; align-items: center; justify-content: center;
  position: relative; overflow: hidden;
}
.brand::before {
  content: ''; position: absolute; width: 600px; height: 600px;
  background: radial-gradient(circle, rgba(99,102,241,0.3) 0%, transparent 70%);
  top: -100px; right: -200px; border-radius: 50%;
}
.brand::after {
  content: ''; position: absolute; width: 400px; height: 400px;
  background: radial-gradient(circle, rgba(167,139,250,0.2) 0%, transparent 70%);
  bottom: -50px; left: -100px; border-radius: 50%;
}
.brand-content {
  position: relative; z-index: 1; text-align: center; color: white;
}
.brand-content h1 {
  font-size: 42px; font-weight: 700; margin: 16px 0 8px; letter-spacing: -1px;
}
.brand-content > p {
  color: rgba(255,255,255,0.7); font-size: 16px; margin-bottom: 40px;
}
.features {
  display: flex; gap: 24px;
}
.feat {
  display: flex; align-items: center; gap: 6px;
  padding: 10px 18px; background: rgba(255,255,255,0.1);
  border-radius: 30px; font-size: 14px; backdrop-filter: blur(10px);
}
.feat span { font-size: 18px; }

/* ========== 右侧表单 ========== */
.form-side {
  flex: 1; display: flex; align-items: center; justify-content: center;
  background: #fafafa;
}
.form-card {
  width: 400px; padding: 48px 40px; background: white;
  border-radius: 16px; box-shadow: 0 4px 24px rgba(0,0,0,0.06);
}
.form-card h2 { font-size: 26px; margin: 0 0 4px; color: #1f2937; }
.form-card .desc { color: #9ca3af; margin: 0 0 32px; font-size: 14px; }

.submit-btn { width: 100%; height: 44px; font-size: 16px; border-radius: 10px; }

.bottom { text-align: center; color: #9ca3af; margin-top: 24px; font-size: 14px; }
.bottom a { color: #6366f1; font-weight: 600; text-decoration: none; }
.bottom a:hover { text-decoration: underline; }
</style>
