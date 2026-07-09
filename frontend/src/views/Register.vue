<template>
  <div class="page">
    <div class="brand">
      <div class="brand-content">
        <h1>加入 CloudSpan</h1>
        <p>免费注册，即刻拥有 1GB 云存储空间</p>
        <div class="perks">
          <div>✅ 1GB 免费空间</div>
          <div>✅ 文件秒传</div>
          <div>✅ 一键分享</div>
        </div>
      </div>
    </div>
    <div class="form-side">
      <div class="form-card">
        <h2>注册账号</h2>
        <p class="desc">创建一个新的 CloudSpan 账号</p>
        <el-form :model="form" :rules="rules" ref="formRef">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="用户名" size="large" :prefix-icon="User" />
          </el-form-item>
          <el-form-item prop="email">
            <el-input v-model="form.email" placeholder="邮箱" size="large" :prefix-icon="Message" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="密码（至少6位）"
                      size="large" :prefix-icon="Lock" show-password />
          </el-form-item>
          <el-form-item prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password"
                      placeholder="确认密码" size="large" :prefix-icon="Lock" show-password
                      @keyup.enter="handleRegister" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" size="large" class="submit-btn"
                       :loading="loading" @click="handleRegister">注 册</el-button>
          </el-form-item>
        </el-form>
        <div class="bottom">
          已有账号？<router-link to="/login">去登录</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { User, Lock, Message } from '@element-plus/icons-vue'

const router = useRouter()
const userStore = useUserStore()

const form = reactive({ username: '', email: '', password: '', confirmPassword: '' })
const loading = ref(false)
const formRef = ref(null)

const validateConfirm = (rule, value, callback) => {
  if (value !== form.password) callback(new Error('两次输入的密码不一致'))
  else callback()
}

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ]
}

const handleRegister = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await userStore.register(form.username, form.password, form.email)
    await userStore.login(form.username, form.password)
    router.push('/drive')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.page { display: flex; height: 100vh; overflow: hidden; }
.brand {
  width: 42%; background: linear-gradient(135deg, #1e1b4b 0%, #312e81 40%, #4338ca 100%);
  display: flex; align-items: center; justify-content: center;
  position: relative; overflow: hidden;
}
.brand::before {
  content: ''; position: absolute; width: 500px; height: 500px;
  background: radial-gradient(circle, rgba(167,139,250,0.3) 0%, transparent 70%);
  bottom: -100px; right: -100px; border-radius: 50%;
}
.brand-content { position: relative; z-index: 1; text-align: center; color: white; }
.brand-content h1 { font-size: 38px; font-weight: 700; margin: 0 0 8px; }
.brand-content > p { color: rgba(255,255,255,0.7); font-size: 16px; margin-bottom: 40px; }
.perks div {
  padding: 8px 0; font-size: 15px; color: rgba(255,255,255,0.85);
}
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
</style>
