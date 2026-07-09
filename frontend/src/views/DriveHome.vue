<template>
  <div class="app">
    <!-- ===== 左侧边栏 ===== -->
    <aside class="sidebar">
      <div class="logo" @click="goRoot">
        <svg viewBox="0 0 32 32" width="32" height="32">
          <defs>
            <linearGradient id="g" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" style="stop-color:#a78bfa"/><stop offset="100%" style="stop-color:#6366f1"/>
            </linearGradient>
          </defs>
          <path d="M20 10c-.5-3.5-3.5-6-7-6-3 0-5.5 2-6 4.5C4.5 9 3 11 3 13.5c0 .5 0 1 .5 1.5-.5 2.5 1 5 3.5 5.5.5 0 1 .5 1.5.5h14c2.5 0 4.5-2 4.5-4.5 0-2-1.5-3.5-3-4 0-.5.5-1 .5-1.5 0-2-1-3.5-2.5-4z"
                fill="url(#g)"/>
        </svg>
        <span>CloudSpan</span>
      </div>

      <el-menu :default-active="activeMenu" @select="onMenuSelect">
        <el-menu-item index="files">
          <el-icon><FolderOpened /></el-icon><span>我的文件</span>
        </el-menu-item>
        <el-menu-item index="recycle">
          <el-icon><Delete /></el-icon><span>回收站</span>
        </el-menu-item>
      </el-menu>

      <!-- 存储用量 -->
      <div class="storage-bar">
        <div class="label">存储空间</div>
        <el-progress
          :percentage="usagePercent"
          :stroke-width="8"
          :color="usagePercent > 80 ? '#ef4444' : '#6366f1'"
        />
        <div class="label-small">{{ formatSize(userStore.userInfo?.usedSpace) }} / {{ formatSize(userStore.userInfo?.totalSpace) }}</div>
      </div>
    </aside>

    <!-- ===== 主区域 ===== -->
    <main class="main">
      <!-- 顶栏 -->
      <header class="topbar">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item @click="goRoot" style="cursor:pointer">根目录</el-breadcrumb-item>
          <el-breadcrumb-item v-for="b in breadcrumb" :key="b.id" @click="enterFolder(b.id)" style="cursor:pointer">
            {{ b.name }}
          </el-breadcrumb-item>
        </el-breadcrumb>

        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-btn">
              <el-avatar :size="32" style="background:#6366f1">{{ userStore.userInfo?.username?.charAt(0)?.toUpperCase() }}</el-avatar>
              <span class="uname">{{ userStore.userInfo?.username }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <!-- 工具栏 -->
      <div class="toolbar">
        <el-button type="primary" @click="showUpload = true"><el-icon><Upload /></el-icon>上传文件</el-button>
        <el-button @click="showNewFolder = true"><el-icon><FolderAdd /></el-icon>新建文件夹</el-button>
        <el-button v-if="showRecycle" type="warning" plain @click="handleClearRecycle" :disabled="fileList.length===0">
          <el-icon><Delete /></el-icon>清空回收站
        </el-button>
      </div>

      <!-- 文件表格 -->
      <div class="table-wrap" v-loading="loading">
        <el-empty v-if="fileList.length===0 && !loading" :description="showRecycle?'回收站为空':'暂无文件，上传或新建吧'" />

        <el-table v-else :data="fileList" style="width:100%" @row-dblclick="openFile"
                  highlight-current-row @row-click="selectFile">
          <el-table-column width="40">
            <template #default="{row}">{{ row.isDir ? '📁' : icon(row.fileExt) }}</template>
          </el-table-column>
          <el-table-column label="文件名" prop="fileName" min-width="200">
            <template #default="{row}">
              <span style="color:#1f2937;font-weight:500">{{ row.fileName }}</span>
            </template>
          </el-table-column>
          <el-table-column label="大小" width="100" align="right">
            <template #default="{row}">
              <span class="dim">{{ row.isDir ? '-' : formatSize(row.fileSize) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="修改时间" width="170" align="center">
            <template #default="{row}">
              <span class="dim">{{ fmtTime(row.updatedAt || row.createdAt) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="220" align="center">
            <template #default="{row}">
              <template v-if="!showRecycle">
                <el-button text type="primary" size="small" @click.stop="handleRename(row)">重命名</el-button>
                <el-button text type="primary" size="small" @click.stop="handleShare(row)">分享</el-button>
                <el-button text type="danger" size="small" @click.stop="handleDelete(row)">删除</el-button>
              </template>
              <template v-else>
                <el-button text type="success" size="small" @click.stop="restoreFile(row.id)">恢复</el-button>
                <el-button text type="danger" size="small" @click.stop="permanentDel(row.id)">彻底删除</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </main>

    <!-- ===== 对话框 ===== -->

    <!-- 上传 -->
    <el-dialog v-model="showUpload" title="上传文件" width="440px" center>
      <el-upload drag :http-request="handleUpload" :show-file-list="false">
        <el-icon :size="48" color="#6366f1"><UploadFilled /></el-icon>
        <div style="margin-top:12px;color:#6b7280">拖拽文件到此处，或点击上传</div>
        <div class="dim" style="margin-top:4px">单文件最大 10MB</div>
      </el-upload>
    </el-dialog>

    <!-- 新建文件夹 -->
    <el-dialog v-model="showNewFolder" title="新建文件夹" width="400px" center>
      <el-input v-model="newFolderName" placeholder="请输入文件夹名称" size="large"
                @keyup.enter="createFolder" />
      <template #footer>
        <el-button @click="showNewFolder=false">取消</el-button>
        <el-button type="primary" @click="createFolder">创建</el-button>
      </template>
    </el-dialog>

    <!-- 分享 -->
    <el-dialog v-model="showShare" title="创建分享链接" width="420px" center>
      <div v-if="!shareResult">
        <p style="margin-bottom:16px">分享文件：<strong>{{ shareFile?.fileName }}</strong></p>
        <el-input v-model="sharePassword" placeholder="提取码（4位数字，留空则无需密码）" maxlength="6" size="large" />
        <el-select v-model="shareDays" placeholder="过期时间" size="large" style="width:100%;margin-top:12px">
          <el-option label="永久有效" :value="0" />
          <el-option label="1 天" :value="1" />
          <el-option label="7 天" :value="7" />
          <el-option label="30 天" :value="30" />
        </el-select>
      </div>
      <div v-else class="share-ok">
        <el-icon :size="40" color="#22c55e"><SuccessFilled /></el-icon>
        <p>分享链接已生成</p>
        <el-input :model-value="shareLink" readonly size="large" />
        <el-button type="success" style="margin-top:8px" @click="copyShare">复制链接</el-button>
      </div>
      <template #footer v-if="!shareResult">
        <el-button @click="showShare=false">取消</el-button>
        <el-button type="primary" @click="createShare" :loading="sharing">生成链接</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  FolderOpened, Delete, Upload, FolderAdd, UploadFilled, SuccessFilled
} from '@element-plus/icons-vue'
import request from '@/utils/request'

const router = useRouter()
const userStore = useUserStore()

// ===== 状态 =====
const fileList = ref([])
const loading = ref(false)
const showUpload = ref(false)
const showNewFolder = ref(false)
const showShare = ref(false)
const showRecycle = ref(false)
const activeMenu = ref('files')
const newFolderName = ref('')
const currentFolderId = ref(null)
const breadcrumb = ref([])
const selectedFile = ref(null)
const shareFile = ref(null)
const sharePassword = ref('')
const shareDays = ref(0)
const shareResult = ref(null)
const sharing = ref(false)

// ===== 计算 =====
const shareLink = computed(() => shareResult.value
  ? `http://localhost:5174/share/${shareResult.value.shareCode}`
  : '')
const usagePercent = computed(() => {
  const u = userStore.userInfo
  if (!u || !u.totalSpace) return 0
  return Math.round((u.usedSpace / u.totalSpace) * 100)
})

// ===== 初始化 =====
onMounted(() => {
  if (!userStore.isLoggedIn()) { router.push('/login'); return }
  loadFiles()
})

// ===== 加载文件 =====
const loadFiles = async () => {
  loading.value = true
  try {
    const url = showRecycle.value ? '/api/file/recycle/list' : '/api/file/list'
    const params = currentFolderId.value ? { parentId: currentFolderId.value } : {}
    const res = await request.get(url, { params })
    fileList.value = res.data || []
  } finally { loading.value = false }
}

// ===== 导航 =====
const openFile = (file) => {
  if (file.isDir) {
    breadcrumb.value.push({ id: file.id, name: file.fileName })
    currentFolderId.value = file.id
    loadFiles()
  } else {
    // 图片/视频直接打开流
    const url = `http://localhost:8080/api/file/${file.id}/stream`
    window.open(url)
  }
}
const goRoot = () => { breadcrumb.value = []; currentFolderId.value = null; loadFiles() }
const enterFolder = (id) => {
  const i = breadcrumb.value.findIndex(b => b.id === id)
  breadcrumb.value = breadcrumb.value.slice(0, i + 1)
  currentFolderId.value = id
  loadFiles()
}
const onMenuSelect = (key) => {
  showRecycle.value = key === 'recycle'
  breadcrumb.value = []
  currentFolderId.value = null
  loadFiles()
}

// ===== 文件操作 =====
const selectFile = (f) => { selectedFile.value = f }

const handleUpload = async (opt) => {
  const fd = new FormData()
  fd.append('file', opt.file)
  if (currentFolderId.value) fd.append('parentId', currentFolderId.value)
  try {
    await request.post('/api/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    ElMessage.success('上传成功')
    showUpload.value = false
    loadFiles()
  } catch (_) {}
}

const createFolder = async () => {
  const name = newFolderName.value.trim()
  if (!name) return
  try {
    await request.post('/api/file/folder', { parentId: currentFolderId.value, folderName: name })
    ElMessage.success('文件夹已创建')
    showNewFolder.value = false
    newFolderName.value = ''
    loadFiles()
  } catch (_) {}
}

const handleRename = async (file) => {
  try {
    const { value } = await ElMessageBox.prompt('请输入新名称', '重命名', { inputValue: file.fileName })
    if (value && value.trim()) {
      await request.put(`/api/file/${file.id}/rename`, { newName: value.trim() })
      ElMessage.success('重命名成功')
      loadFiles()
    }
  } catch (_) {}
}

const handleDelete = async (file) => {
  try {
    await ElMessageBox.confirm(`确定删除「${file.fileName}」？文件将移到回收站。`, '删除', { type: 'warning' })
    await request.delete(`/api/file/${file.id}`)
    ElMessage.success('已移到回收站')
    loadFiles()
  } catch (_) {}
}

// ===== 回收站 =====
const restoreFile = async (id) => {
  await request.put(`/api/file/recycle/${id}/restore`)
  ElMessage.success('已恢复')
  loadFiles()
}
const permanentDel = async (id) => {
  try {
    await ElMessageBox.confirm('此操作不可撤销，确定永久删除？', '警告', { type: 'error' })
    await request.delete(`/api/file/recycle/${id}/permanent`)
    ElMessage.success('已永久删除')
    loadFiles()
  } catch (_) {}
}
const handleClearRecycle = async () => {
  try {
    await ElMessageBox.confirm('确定清空整个回收站？此操作不可撤销！', '警告', { type: 'error' })
    // batch delete all visible files
    for (const f of fileList.value) {
      await request.delete(`/api/file/recycle/${f.id}/permanent`)
    }
    ElMessage.success('回收站已清空')
    loadFiles()
  } catch (_) {}
}

// ===== 分享 =====
const handleShare = (file) => {
  shareFile.value = file
  sharePassword.value = ''
  shareDays.value = 0
  shareResult.value = null
  showShare.value = true
}
const createShare = async () => {
  sharing.value = true
  try {
    const body = {
      fileId: shareFile.value.id,
      password: sharePassword.value || null,
      expireDays: shareDays.value || null
    }
    const res = await request.post('/api/share', body)
    shareResult.value = res.data
  } finally { sharing.value = false }
}
const copyShare = () => {
  navigator.clipboard.writeText(shareLink.value)
  ElMessage.success('已复制到剪贴板')
}

// ===== 其他 =====
const handleCommand = (c) => {
  if (c === 'logout') { userStore.logout(); router.push('/login') }
}

const icon = (ext) => {
  const m = { '.jpg':'🖼️','.jpeg':'🖼️','.png':'🖼️','.gif':'🖼️','.webp':'🖼️',
    '.mp4':'🎬','.mkv':'🎬','.avi':'🎬','.mp3':'🎵','.wav':'🎵','.flac':'🎵',
    '.pdf':'📕','.doc':'📝','.docx':'📝','.xls':'📊','.xlsx':'📊','.ppt':'📽️','.pptx':'📽️',
    '.zip':'📦','.rar':'📦','.7z':'📦','.txt':'📄','.java':'☕','.py':'🐍','.md':'📄' }
  return m[ext] || '📎'
}
const formatSize = (bytes) => {
  if (!bytes) return '0 B'
  const u = ['B','KB','MB','GB']; let i = 0, s = bytes
  while (s >= 1024 && i < u.length-1) { s/=1024; i++ }
  return s.toFixed(1)+' '+u[i]
}
const fmtTime = (t) => {
  if (!t) return '-'
  return new Date(t).toLocaleString('zh-CN', { month:'2-digit', day:'2-digit', hour:'2-digit', minute:'2-digit' })
}
</script>

<style>
/* 全局：去掉默认边距 */
body { margin: 0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }
</style>

<style scoped>
.app { display: flex; height: 100vh; background: #f3f4f6; }

/* ===== 侧边栏 ===== */
.sidebar {
  width: 220px; background: white; display: flex; flex-direction: column;
  border-right: 1px solid #e5e7eb; flex-shrink: 0;
}
.logo {
  display: flex; align-items: center; gap: 10px; padding: 20px 16px;
  cursor: pointer; font-size: 18px; font-weight: 700; color: #1f2937;
}
.storage-bar {
  margin-top: auto; padding: 16px;
}
.storage-bar .label { font-size: 13px; color: #6b7280; margin-bottom: 8px; }
.storage-bar .label-small { font-size: 12px; color: #9ca3af; margin-top: 8px; text-align: center; }

/* ===== 主区域 ===== */
.main { flex: 1; display: flex; flex-direction: column; overflow: hidden; }

.topbar {
  display: flex; justify-content: space-between; align-items: center;
  padding: 0 24px; height: 56px; background: white; border-bottom: 1px solid #e5e7eb;
}
.header-right { display: flex; align-items: center; }
.user-btn {
  display: flex; align-items: center; gap: 8px; cursor: pointer; color: #374151;
}
.uname { font-size: 14px; font-weight: 500; }

.toolbar {
  display: flex; gap: 8px; padding: 16px 24px;
}

.table-wrap {
  flex: 1; overflow: auto; margin: 0 24px 16px; background: white;
  border-radius: 12px; box-shadow: 0 1px 3px rgba(0,0,0,0.06);
}

.dim { color: #9ca3af; font-size: 13px; }

/* 分享成功 */
.share-ok { text-align: center; }
.share-ok p { margin: 12px 0 8px; color: #374151; font-weight: 600; }
</style>
