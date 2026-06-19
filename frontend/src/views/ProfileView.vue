<template>
  <div class="profile">
    <h2>个人中心</h2>

    <el-tabs v-model="activeTab">
      <!-- 个人信息 Tab -->
      <el-tab-pane label="个人信息" name="info">
        <el-card v-loading="profileLoading">
          <template v-if="!editing">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="学号">{{ profile.studentId || '-' }}</el-descriptions-item>
              <el-descriptions-item label="用户名">{{ profile.username || '-' }}</el-descriptions-item>
              <el-descriptions-item label="姓名">{{ profile.realName || '-' }}</el-descriptions-item>
              <el-descriptions-item label="手机号">{{ profile.phone || '-' }}</el-descriptions-item>
              <el-descriptions-item label="邮箱">{{ profile.email || '-' }}</el-descriptions-item>
              <el-descriptions-item label="院系">{{ profile.department || '-' }}</el-descriptions-item>
              <el-descriptions-item label="班级">{{ profile.className || '-' }}</el-descriptions-item>
              <el-descriptions-item label="角色">
                <el-tag :type="profile.role === 2 || profile.role === 3 ? 'danger' : 'primary'" size="small">
                  {{ roleMap[profile.role] || '未知' }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="信用分">
                <span :class="creditScoreClass">{{ profile.creditScore ?? 100 }}</span>
              </el-descriptions-item>
            </el-descriptions>
            <div class="action-bar">
              <el-button type="primary" @click="enterEdit">编辑资料</el-button>
            </div>
          </template>

          <template v-else>
            <el-form :model="editForm" :rules="editRules" ref="editFormRef" label-width="80px">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="姓名" prop="realName">
                    <el-input v-model="editForm.realName" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="手机号" prop="phone">
                    <el-input v-model="editForm.phone" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-form-item label="邮箱" prop="email">
                    <el-input v-model="editForm.email" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="院系" prop="department">
                    <el-input v-model="editForm.department" />
                  </el-form-item>
                </el-col>
              </el-row>
              <el-form-item label="班级" prop="className">
                <el-input v-model="editForm.className" style="max-width:calc(50% - 10px)" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
                <el-button @click="cancelEdit">取消</el-button>
              </el-form-item>
            </el-form>
          </template>
        </el-card>
      </el-tab-pane>

      <!-- 信用记录 Tab -->
      <el-tab-pane label="信用记录" name="credit">
        <el-card>
          <el-table :data="creditLogs" v-loading="creditLoading" empty-text="暂无信用变动记录" stripe>
            <el-table-column prop="changeTime" label="变动时间" width="180" />
            <el-table-column prop="reason" label="变动原因" min-width="200" />
            <el-table-column label="变动分值" width="120">
              <template #default="{ row }">
                <span :class="row.changeValue > 0 ? 'credit-up' : 'credit-down'">
                  {{ row.changeValue > 0 ? '+' : '' }}{{ row.changeValue }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="scoreBefore" label="变动前分数" width="120" />
            <el-table-column prop="scoreAfter" label="变动后分数" width="120" />
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useAuthStore } from '@/stores/useAuthStore'
import { getUserProfile, updateUserProfile, getCreditLogs } from '@/api/user'
import type { UserProfile, CreditLog } from '@/api/user'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'

const auth = useAuthStore()
const activeTab = ref('info')

const userId = computed(() => auth.getUserId())

// ---------- 个人信息 ----------
const profile = ref<UserProfile>({
  id: 0,
  studentId: '',
  username: '',
  realName: '',
  phone: '',
  email: '',
  department: '',
  className: '',
  role: 1,
  creditScore: 100
})
const profileLoading = ref(false)
const editing = ref(false)
const saving = ref(false)
const editFormRef = ref<FormInstance>()

const editForm = reactive({
  realName: '',
  phone: '',
  email: '',
  department: '',
  className: ''
})

const editRules: FormRules = {
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '请输入正确的邮箱', trigger: 'blur' }]
}

const roleMap: Record<number, string> = {
  1: '普通用户',
  2: '管理员',
  3: '超级管理员'
}

const creditScoreClass = computed(() => {
  const score = profile.value.creditScore ?? 100
  if (score >= 90) return 'score-high'
  if (score >= 70) return 'score-medium'
  return 'score-low'
})

async function loadProfile() {
  if (!userId.value) return
  profileLoading.value = true
  try {
    const data: any = await getUserProfile(userId.value)
    if (data) {
      profile.value = { ...profile.value, ...data }
    }
  } catch {
    ElMessage.error('加载个人信息失败')
  } finally {
    profileLoading.value = false
  }
}

function enterEdit() {
  editForm.realName = profile.value.realName
  editForm.phone = profile.value.phone
  editForm.email = profile.value.email
  editForm.department = profile.value.department
  editForm.className = profile.value.className
  editing.value = true
}

function cancelEdit() {
  editing.value = false
}

async function handleSave() {
  if (!userId.value) return
  const valid = await editFormRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    await updateUserProfile(userId.value, { ...editForm })
    ElMessage.success('保存成功')
    editing.value = false
    await loadProfile()
  } catch {
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

// ---------- 信用记录 ----------
const creditLogs = ref<CreditLog[]>([])
const creditLoading = ref(false)

async function loadCreditLogs() {
  if (!userId.value) return
  creditLoading.value = true
  try {
    const data: any = await getCreditLogs(userId.value, { page: 1, size: 50 })
    if (Array.isArray(data)) {
      creditLogs.value = data
    } else if (data && data.records) {
      creditLogs.value = data.records
    } else {
      creditLogs.value = data || []
    }
  } catch {
    ElMessage.error('加载信用记录失败')
  } finally {
    creditLoading.value = false
  }
}

onMounted(() => {
  loadProfile()
  loadCreditLogs()
})
</script>

<style scoped>
.profile { max-width: 1000px; margin: 0 auto; }
.profile h2 { font-size: 24px; margin-bottom: 20px; color: #303133; }
.action-bar { margin-top: 20px; }
.score-high { color: #67c23a; font-weight: bold; font-size: 18px; }
.score-medium { color: #e6a23c; font-weight: bold; font-size: 18px; }
.score-low { color: #f56c6c; font-weight: bold; font-size: 18px; }
.credit-up { color: #67c23a; font-weight: bold; }
.credit-down { color: #f56c6c; font-weight: bold; }
</style>
