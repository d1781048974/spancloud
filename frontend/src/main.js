import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)

// 路由：页面跳转
app.use(router)

// Pinia：跨组件状态管理（Token、用户信息）
app.use(createPinia())

// Element Plus：UI 组件库（按钮、表单、表格、对话框...）
app.use(ElementPlus)

app.mount('#app')
