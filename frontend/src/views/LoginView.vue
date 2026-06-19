<template>
  <div class="login-container">
    <el-card class="login-card">
      <h2>校园自习室预约系统</h2>
      <p class="subtitle">登录您的账号</p>
      <el-form :model="form" :rules="rules" ref="formRef" @submit.prevent="handleLogin">
        <el-form-item prop="studentId">
          <el-input v-model="form.studentId" placeholder="学号" size="large" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" size="large" show-password />
        </el-form-item>
        <el-form-item>
          <div class="extra-links">
            <el-checkbox v-model="rememberMe">记住密码</el-checkbox>
            <a class="forgot-link" @click="handleForgotPassword">忘记密码？</a>
          </div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" :loading="loading" style="width:100%" @click="handleLogin">登 录</el-button>
        </el-form-item>
      </el-form>
      <p class="register-link">还没有账号？<router-link to="/register">立即注册</router-link></p>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/useAuthStore'
import { ElMessage } from 'element-plus'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const loading = ref(false)
const rememberMe = ref(false)
const form = reactive({ studentId: '', password: '' })
const rules = {
  studentId: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  password: [{ required: true, min: 6, message: '密码至少6位', trigger: 'blur' }]
}

onMounted(() => {
  const saved = localStorage.getItem('remembered_studentId')
  if (saved) {
    form.studentId = saved
    rememberMe.value = true
  }
})

async function handleLogin() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await auth.login(form)

    if (rememberMe.value) {
      localStorage.setItem('remembered_studentId', form.studentId)
    } else {
      localStorage.removeItem('remembered_studentId')
    }

    ElMessage.success('登录成功')

    // 管理员角色(2/3)跳转到管理后台，普通用户跳转到首页
    const role = auth.userInfo?.role
    if (role === 2 || role === 3) {
      router.push('/admin')
    } else {
      router.push('/')
    }
  } catch (e: any) {
    // 显示后端返回的具体错误信息
    const msg = e?.response?.data?.message || e?.message || '登录失败，请检查账号密码'
    ElMessage.error(msg)
  } finally {
    loading.value = false
  }
}

function handleForgotPassword() {
  ElMessage.info('请联系管理员重置密码')
}
</script>

<style scoped>
.login-container { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); }
.login-card { width: 420px; padding: 32px; }
.login-card h2 { text-align: center; margin-bottom: 8px; color: #303133; }
.subtitle { text-align: center; color: #909399; margin-bottom: 24px; }
.extra-links { display: flex; justify-content: space-between; align-items: center; width: 100%; }
.forgot-link { color: #409eff; font-size: 14px; cursor: pointer; text-decoration: none; }
.forgot-link:hover { color: #66b1ff; }
.register-link { text-align: center; color: #909399; font-size: 14px; }
</style>
