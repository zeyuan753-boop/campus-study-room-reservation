<template>
  <el-container class="admin-layout">
    <!-- 左侧边栏 -->
    <el-aside width="220px" class="admin-aside">
      <div class="aside-header">
        <el-icon :size="24"><School /></el-icon>
        <span>自习室预约管理</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        router
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409eff"
      >
        <el-menu-item index="/admin">
          <el-icon><DataAnalysis /></el-icon>
          <span>数据看板</span>
        </el-menu-item>
        <el-menu-item index="/admin/rooms">
          <el-icon><OfficeBuilding /></el-icon>
          <span>自习室管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/violations">
          <el-icon><Warning /></el-icon>
          <span>违规管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/ai-alerts">
          <el-icon><Cpu /></el-icon>
          <span>AI预警</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <!-- 右侧内容 -->
    <el-container>
      <!-- 顶栏 -->
      <el-header class="admin-header">
        <div class="header-title">校园自习室预约系统 - 管理后台</div>
        <div class="header-right">
          <el-dropdown trigger="click">
            <span class="admin-user">
              <el-icon><UserFilled /></el-icon>
              <span>{{ auth.userInfo?.realName || '管理员' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="$router.push('/')">
                  <el-icon><HomeFilled /></el-icon> 返回前台
                </el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 主内容区域 -->
      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/useAuthStore'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const activeMenu = computed(() => {
  const path = route.path
  if (path.startsWith('/admin/rooms')) return '/admin/rooms'
  if (path.startsWith('/admin/violations')) return '/admin/violations'
  if (path.startsWith('/admin/ai-alerts')) return '/admin/ai-alerts'
  return '/admin'
})

function handleLogout() {
  auth.logout()
}
</script>

<style scoped>
.admin-layout {
  min-height: 100vh;
}

.admin-aside {
  background-color: #304156;
  overflow-y: auto;
}

.aside-header {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-size: 16px;
  font-weight: bold;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  padding: 0 24px;
  height: 60px;
}

.header-title {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
}

.header-right {
  display: flex;
  align-items: center;
}

.admin-user {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  color: #606266;
  font-size: 14px;
}

.admin-user:hover {
  color: #409eff;
}

.admin-main {
  background: #f0f2f5;
  padding: 20px;
  min-height: calc(100vh - 60px);
  overflow-y: auto;
}

:deep(.el-menu) {
  border-right: none;
}
</style>
