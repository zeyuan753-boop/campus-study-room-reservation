<template>
  <div class="room-detail" v-if="room">
    <el-page-header @back="$router.back()" :content="room.name" />
    <el-row :gutter="24" style="margin-top:24px">
      <el-col :span="16">
        <el-card>
          <h3>座位平面图</h3>
          <div class="seat-grid">
            <div v-for="seat in seats" :key="seat.id" :class="['seat', seatClass(seat)]"
                 @click="selectSeat(seat)">
              {{ seat.seatNumber }}
              <el-tooltip v-if="seat.status===1" content="点击预约">
                <span class="seat-hint">可预约</span>
              </el-tooltip>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <h3>预约信息</h3>
          <div v-if="selectedSeat" class="booking-panel">
            <p>已选座位：<strong>{{ selectedSeat.seatNumber }}</strong></p>
            <el-date-picker v-model="bookingDate" type="date" placeholder="选择日期"
              :disabled-date="d => d.getTime() < Date.now() - 86400000 || d.getTime() > Date.now() + 7*86400000" />
            <div class="time-picker">
              <el-time-select v-model="startTime" :max-time="endTime" placeholder="开始时间"
                start="08:00" step="01:00" end="21:00" />
              <span>至</span>
              <el-time-select v-model="endTime" :min-time="startTime" placeholder="结束时间"
                start="08:00" step="01:00" end="22:00" />
            </div>
            <el-button type="primary" size="large" style="width:100%;margin-top:16px"
              :disabled="!canBook" @click="handleBook" :loading="booking">
              {{ canBook ? '确认预约' : '请完善预约信息' }}
            </el-button>
          </div>
          <div v-else class="empty-hint">
            <p>请点击左侧座位图选择座位</p>
          </div>
          <el-divider />
          <div class="room-info">
            <p><el-icon><Location /></el-icon> {{ room.campus }} · {{ room.building }}{{ room.floor }}楼</p>
            <p>空闲：{{ room.availableSeats }}/{{ room.totalSeats }} 座</p>
            <p>设施：{{ facilities.join('、') }}</p>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getRoomDetail, getRoomSeats } from '@/api/room'
import { createReservation } from '@/api/reservation'
import { useAuthStore } from '@/stores/useAuthStore'
import { ElMessage } from 'element-plus'

const route = useRoute()
const auth = useAuthStore()
const room = ref<any>(null)
const seats = ref<any[]>([])
const selectedSeat = ref<any>(null)
const bookingDate = ref<any>(null)
const startTime = ref('')
const endTime = ref('')
const booking = ref(false)

const canBook = computed(() => selectedSeat.value && bookingDate.value && startTime.value && endTime.value)
const facilities = computed(() => {
  try { return JSON.parse(room.value?.facilities || '[]').map((f: string) => ({ WIFI: 'WiFi', AC: '空调', POWER: '电源' }[f] || f)) }
  catch { return [] }
})

function seatClass(seat: any) {
  return { available: seat.status === 1, reserved: seat.status === 2, occupied: seat.status === 3, maintenance: seat.status === 4, selected: selectedSeat.value?.id === seat.id }
}
function selectSeat(seat: any) {
  if (seat.status !== 1) return
  selectedSeat.value = seat
}

async function handleBook() {
  if (!auth.isLoggedIn) { ElMessage.warning('请先登录'); return }
  booking.value = true
  try {
    await createReservation({
      userId: auth.getUserId(), roomId: room.value.id, seatId: selectedSeat.value.id,
      date: bookingDate.value.toISOString().split('T')[0], startTime: startTime.value, endTime: endTime.value
    })
    ElMessage.success('预约成功！请在预约时间前15分钟到达并签到')
    selectedSeat.value = null; bookingDate.value = null; startTime.value = ''; endTime.value = ''
    seats.value = await getRoomSeats(room.value.id)
  } catch { ElMessage.error('预约失败') }
  finally { booking.value = false }
}

onMounted(async () => {
  const id = Number(route.params.id)
  if (isNaN(id) || id <= 0) {
    ElMessage.error('无效的自习室ID')
    return
  }
  try {
    room.value = await getRoomDetail(id)
    seats.value = await getRoomSeats(id)
  } catch {
    ElMessage.error('加载自习室详情失败')
  }
})
</script>

<style scoped>
.seat-grid { display: grid; grid-template-columns: repeat(8, 1fr); gap: 8px; margin-top: 16px; }
.seat { padding: 8px; text-align: center; border-radius: 6px; font-size: 12px; cursor: default; border: 2px solid transparent; }
.seat.available { background: #e1f3d8; border-color: #67c23a; cursor: pointer; }
.seat.reserved { background: #faecd8; border-color: #e6a23c; }
.seat.occupied { background: #fde2e2; border-color: #f56c6c; }
.seat.maintenance { background: #f0f0f0; border-color: #c0c4cc; }
.seat.selected { border-color: #409eff; transform: scale(1.05); box-shadow: 0 0 8px rgba(64,158,255,0.4); }
.seat-hint { display: none; font-size: 10px; color: #67c23a; }
.seat.available:hover .seat-hint { display: inline; }
.booking-panel { margin-top: 12px; }
.time-picker { display: flex; align-items: center; gap: 8px; margin-top: 12px; }
.empty-hint { padding: 40px 0; text-align: center; color: #909399; }
.room-info { font-size: 14px; color: #606266; display: flex; flex-direction: column; gap: 4px; }
</style>
