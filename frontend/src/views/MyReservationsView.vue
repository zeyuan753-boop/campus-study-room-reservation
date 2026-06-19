<template>
  <div class="my-reservations">
    <h2>我的预约</h2>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="进行中" name="active" />
      <el-tab-pane label="历史记录" name="history" />
    </el-tabs>
    <el-table :data="filteredReservations" v-loading="loading" empty-text="暂无预约记录">
      <el-table-column prop="roomId" label="自习室ID" width="100" />
      <el-table-column prop="seatId" label="座位号" width="100" />
      <el-table-column prop="reservationDate" label="日期" width="120" />
      <el-table-column label="时段" width="160">
        <template #default="{row}">{{ row.startTime }} - {{ row.endTime }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{row}">
          <el-tag :type="statusMap[row.status]?.type">{{ statusMap[row.status]?.text }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{row}">
          <el-button v-if="row.status===0" type="success" size="small" @click="handleCheckIn(row)">签到</el-button>
          <el-button v-if="row.status===1" type="warning" size="small" @click="handleCheckOut(row)">签退</el-button>
          <el-button v-if="row.status===0" type="danger" size="small" @click="handleCancel(row)">取消</el-button>
          <span v-if="row.status>=2">-</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { getMyReservations, cancelReservation } from '@/api/reservation'
import { checkIn, checkOut } from '@/api/attendance'
import { useAuthStore } from '@/stores/useAuthStore'
import { ElMessage, ElMessageBox } from 'element-plus'

const auth = useAuthStore()
const activeTab = ref('active')
const reservations = ref<any[]>([])
const loading = ref(false)
const statusMap: Record<number, any> = {
  0: { text: '待签到', type: 'warning' },
  1: { text: '使用中', type: 'success' },
  2: { text: '已完成', type: 'info' },
  3: { text: '已取消', type: 'info' },
  4: { text: '已违约', type: 'danger' }
}

const filteredReservations = computed(() => {
  const list = Array.isArray(reservations.value) ? reservations.value : []
  if (activeTab.value === 'active') return list.filter(r => r.status === 0 || r.status === 1)
  return list.filter(r => r.status >= 2)
})

async function loadData() {
  const uid = auth.getUserId()
  if (!uid) return
  loading.value = true
  try { reservations.value = await getMyReservations(uid) || [] }
  catch { reservations.value = [] }
  finally { loading.value = false }
}

async function handleCheckIn(row: any) {
  try {
    await checkIn(row.id)
    ElMessage.success('签到成功！')
    await loadData()
  } catch { ElMessage.error('签到失败') }
}

async function handleCheckOut(row: any) {
  try {
    await checkOut(row.id)
    ElMessage.success('签退成功！座位已释放')
    await loadData()
  } catch { ElMessage.error('签退失败') }
}

async function handleCancel(row: any) {
  await ElMessageBox.confirm('确认取消此预约？', '确认取消', { type: 'warning' })
  try {
    await cancelReservation(row.id, auth.getUserId())
    ElMessage.success('预约已取消')
    await loadData()
  } catch { /* cancelled */ }
}

// 监听登录状态变化，自动刷新
watch(() => auth.isLoggedIn, (val) => { if (val) loadData() })

onMounted(() => { if (auth.isLoggedIn) loadData() })
</script>
