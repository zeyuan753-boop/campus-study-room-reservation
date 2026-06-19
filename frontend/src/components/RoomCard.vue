<template>
  <el-card class="room-card" shadow="hover" @click="$emit('click')">
    <div class="card-header">
      <h3>{{ room.name }}</h3>
      <el-tag :type="statusType" size="small">{{ statusText }}</el-tag>
    </div>
    <div class="card-body">
      <p class="location"><el-icon><Location /></el-icon> {{ room.campus }} · {{ room.building }}{{ room.floor }}楼</p>
      <div class="seats-info">
        <el-progress :percentage="occupancyRate" :color="progressColor" :stroke-width="8" />
        <span class="seats-text">空闲 {{ room.availableSeats }}/{{ room.totalSeats }} 座</span>
      </div>
      <div class="facilities">
        <el-tag v-for="f in facilities" :key="f" size="small" effect="plain">{{ f }}</el-tag>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ room: any }>()
defineEmits(['click'])

const occupancyRate = computed(() =>
  props.room.totalSeats ? Math.round((1 - props.room.availableSeats / props.room.totalSeats) * 100) : 0
)
const statusType = computed(() => props.room.status === 1 ? 'success' : props.room.status === 2 ? 'danger' : 'warning')
const statusText = computed(() => ({ 1: '开放', 2: '关闭', 3: '维护' }[props.room.status] || '未知'))
const progressColor = computed(() => {
  if (occupancyRate.value > 80) return '#F56C6C'
  if (occupancyRate.value > 50) return '#E6A23C'
  return '#67C23A'
})
const facilities = computed(() => {
  try { return JSON.parse(props.room.facilities || '[]').map((f: string) => ({ WIFI: 'WiFi', AC: '空调', POWER: '电源' }[f] || f)) }
  catch { return [] }
})
</script>

<style scoped>
.room-card { cursor: pointer; transition: transform 0.2s; }
.room-card:hover { transform: translateY(-4px); }
.card-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.card-header h3 { font-size: 17px; }
.location { color: #909399; font-size: 13px; margin-bottom: 12px; display: flex; align-items: center; gap: 4px; }
.seats-info { margin-bottom: 12px; }
.seats-text { font-size: 13px; color: #606266; margin-top: 4px; display: block; }
.facilities { display: flex; gap: 6px; flex-wrap: wrap; }
</style>
