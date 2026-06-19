<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic :value="dashboard.todayReservations" title="今日预约数">
            <template #suffix>
              <span :class="reservationTrend >= 0 ? 'trend-up' : 'trend-down'" class="trend-tag">
                <el-icon><component :is="reservationTrend >= 0 ? 'Top' : 'Bottom'" /></el-icon>
                {{ Math.abs(reservationTrend) }}%
              </span>
            </template>
          </el-statistic>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic :value="dashboard.currentActive" title="当前在座人数">
            <template #suffix>
              <el-icon :size="18" color="#67c23a"><User /></el-icon>
            </template>
          </el-statistic>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card-warning">
          <el-statistic :value="dashboard.todayViolations" title="今日违规数">
            <template #suffix>
              <el-icon :size="18" color="#f56c6c"><WarningFilled /></el-icon>
            </template>
          </el-statistic>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic :value="dashboard.seatUtilization" title="座位利用率">
            <template #suffix>
              <span class="unit">%</span>
            </template>
          </el-statistic>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <span class="card-title">预约趋势图（近7天）</span>
          </template>
          <v-chart :option="trendChartOption" autoresize style="height: 340px" v-if="!chartLoading" />
          <el-skeleton :rows="8" animated v-else />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <span class="card-title">热门自习室 Top5</span>
          </template>
          <v-chart :option="topRoomChartOption" autoresize style="height: 340px" v-if="!chartLoading" />
          <el-skeleton :rows="8" animated v-else />
        </el-card>
      </el-col>
    </el-row>

    <!-- 最近违规记录 -->
    <el-card shadow="hover" class="table-card">
      <template #header>
        <span class="card-title">最近违规记录</span>
      </template>
      <el-table :data="dashboard.recentViolations" stripe v-loading="tableLoading" empty-text="暂无违规记录">
        <el-table-column prop="userName" label="用户" min-width="100" />
        <el-table-column prop="violationType" label="类型" min-width="100">
          <template #default="{ row }">
            <el-tag :type="violationTagType(row.violationType)" size="small">
              {{ violationTypeLabel(row.violationType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="deductedScore" label="扣除分数" width="100" align="center">
          <template #default="{ row }">
            <span class="deduct-score">-{{ row.deductedScore }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" width="170" />
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { LineChart, BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent, LegendComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import 'echarts'
import { getDashboard, type DashboardData } from '@/api/statistics'

use([CanvasRenderer, LineChart, BarChart, GridComponent, TooltipComponent, LegendComponent])

const chartLoading = ref(true)
const tableLoading = ref(true)
let refreshTimer: ReturnType<typeof setInterval> | null = null

const dashboard = reactive<DashboardData>({
  todayReservations: 0,
  yesterdayReservations: 0,
  currentActive: 0,
  todayViolations: 0,
  seatUtilization: 0,
  reservationTrend: [],
  topRooms: [],
  recentViolations: []
})

const reservationTrend = computed(() => {
  if (!dashboard.yesterdayReservations) return 0
  const diff = dashboard.todayReservations - dashboard.yesterdayReservations
  return Math.round((diff / dashboard.yesterdayReservations) * 100)
})

const trendChartOption = computed(() => ({
  tooltip: {
    trigger: 'axis',
    axisPointer: { type: 'cross' }
  },
  grid: { left: 50, right: 20, top: 20, bottom: 40 },
  xAxis: {
    type: 'category',
    data: dashboard.reservationTrend.map((item) => item.date),
    axisLabel: { color: '#666' },
    axisLine: { lineStyle: { color: '#ddd' } }
  },
  yAxis: {
    type: 'value',
    name: '预约数',
    minInterval: 1,
    axisLabel: { color: '#666' },
    splitLine: { lineStyle: { color: '#eee' } }
  },
  series: [
    {
      type: 'line',
      data: dashboard.reservationTrend.map((item) => item.count),
      smooth: true,
      symbol: 'circle',
      symbolSize: 8,
      lineStyle: { color: '#409eff', width: 3 },
      itemStyle: { color: '#409eff' },
      areaStyle: {
        color: {
          type: 'linear',
          x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: 'rgba(64, 158, 255, 0.3)' },
            { offset: 1, color: 'rgba(64, 158, 255, 0.05)' }
          ]
        }
      }
    }
  ]
}))

const topRoomChartOption = computed(() => ({
  tooltip: {
    trigger: 'axis',
    axisPointer: { type: 'shadow' }
  },
  grid: { left: 110, right: 40, top: 10, bottom: 20 },
  xAxis: {
    type: 'value',
    name: '预约次数',
    axisLabel: { color: '#666' },
    splitLine: { lineStyle: { color: '#eee' } }
  },
  yAxis: {
    type: 'category',
    data: dashboard.topRooms.map((item) => item.name).reverse(),
    axisLabel: { color: '#333', width: 100, overflow: 'truncate' },
    inverse: true
  },
  series: [
    {
      type: 'bar',
      data: [...dashboard.topRooms].reverse().map((item) => ({
        value: item.count,
        itemStyle: {
          color: {
            type: 'linear',
            x: 0, y: 0, x2: 0, y2: 1,
            colorStops: [
              { offset: 0, color: '#409eff' },
              { offset: 1, color: '#79bbff' }
            ]
          },
          borderRadius: [0, 4, 4, 0]
        }
      })),
      barMaxWidth: 32,
      label: { show: true, position: 'right', color: '#666' }
    }
  ]
}))

function violationTagType(type: string): 'danger' | 'warning' | '' {
  const map: Record<string, 'danger' | 'warning' | ''> = {
    NOSHOW: 'danger',
    LATE: 'warning',
    EARLY_LEAVE: 'warning',
    PROXY: '',
    GHOST: 'danger'
  }
  return map[type] || ''
}

function violationTypeLabel(type: string): string {
  const map: Record<string, string> = {
    NOSHOW: '未到场',
    LATE: '迟到',
    EARLY_LEAVE: '早退',
    PROXY: '代签',
    GHOST: '幽灵占座'
  }
  return map[type] || type
}

function statusTagType(status: string): 'success' | 'warning' | 'info' | 'danger' | '' {
  const map: Record<string, 'success' | 'warning' | 'info' | 'danger' | ''> = {
    CONFIRMED: 'danger',
    PENDING: 'warning',
    APPEALED: 'info',
    REJECTED: ''
  }
  return map[status] || ''
}

function statusLabel(status: string): string {
  const map: Record<string, string> = {
    CONFIRMED: '已确认',
    PENDING: '待审核',
    APPEALED: '申诉中',
    REJECTED: '已驳回'
  }
  return map[status] || status
}

async function fetchDashboard() {
  try {
    const data = await getDashboard()
    Object.assign(dashboard, data)
  } catch {
    // error handled by request interceptor
  } finally {
    chartLoading.value = false
    tableLoading.value = false
  }
}

onMounted(() => {
  fetchDashboard()
  refreshTimer = setInterval(fetchDashboard, 30000)
})

onUnmounted(() => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
    refreshTimer = null
  }
})
</script>

<style scoped>
.dashboard {
  max-width: 1400px;
}

.stat-cards {
  margin-bottom: 16px;
}

.stat-card {
  text-align: center;
}

.stat-card :deep(.el-statistic__head) {
  color: #909399;
  font-size: 14px;
  font-weight: 500;
}

.stat-card :deep(.el-statistic__number) {
  font-size: 28px;
  color: #303133;
}

.trend-tag {
  font-size: 13px;
  margin-left: 8px;
  display: inline-flex;
  align-items: center;
  gap: 2px;
}

.trend-up {
  color: #67c23a;
}

.trend-down {
  color: #f56c6c;
}

.unit {
  font-size: 16px;
  color: #909399;
}

.chart-row {
  margin-bottom: 16px;
}

.card-title {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
}

.table-card {
  margin-bottom: 16px;
}

.deduct-score {
  color: #f56c6c;
  font-weight: 500;
}

:deep(.el-skeleton) {
  padding: 40px 20px;
}
</style>
