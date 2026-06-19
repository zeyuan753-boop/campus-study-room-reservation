<template>
  <el-container class="layout">
    <el-header class="header">
      <div class="logo" @click="$router.push('/')">
        <el-icon><School /></el-icon>
        <span>校园自习室预约</span>
      </div>
      <el-menu mode="horizontal" :default-active="$route.path" router>
        <el-menu-item index="/home">首页</el-menu-item>
        <el-menu-item index="/rooms">自习室</el-menu-item>
        <el-menu-item index="/my-reservations">我的预约</el-menu-item>
      </el-menu>
      <div class="header-right">
        <template v-if="auth.isLoggedIn">
          <el-dropdown>
            <span class="user-info">{{ auth.userInfo?.realName || '用户' }}</span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="$router.push('/profile')">个人中心</el-dropdown-item>
                <el-dropdown-item @click="auth.logout()">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <template v-else>
          <el-button type="primary" @click="$router.push('/login')">登录</el-button>
          <el-button @click="$router.push('/register')">注册</el-button>
        </template>
      </div>
    </el-header>
    <el-main>
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup lang="ts">
import { useAuthStore } from '@/stores/useAuthStore'
const auth = useAuthStore()
</script>

<style scoped>
.layout { min-height: 100vh; }
.header { display: flex; align-items: center; background: #fff; box-shadow: 0 1px 4px rgba(0,0,0,0.08); padding: 0 24px; position: sticky; top: 0; z-index: 100; }
.logo { display: flex; align-items: center; gap: 8px; font-size: 20px; font-weight: bold; color: #409eff; cursor: pointer; margin-right: 40px; }
.header-right { margin-left: auto; display: flex; align-items: center; gap: 12px; }
.user-info { cursor: pointer; color: #333; }
el-main { padding: 24px; max-width: 1400px; margin: 0 auto; }
</style>
