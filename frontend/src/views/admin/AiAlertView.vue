<template>
  <div class="ai-alert">
    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card-warning">
          <el-statistic :value="alertStats.pending" title="待处理预警数">
            <template #suffix>
              <el-icon :size="18" color="#e6a23c"><WarningFilled /></el-icon>
            </template>
          </el-statistic>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic :value="alertStats.detectedToday" title="今日检测数" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card-danger">
          <el-statistic :value="alertStats.confirmedCount" title="确认违规数" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card stat-card-success">
          <el-statistic :value="alertStats.accuracy" title="准确率">
            <template #suffix>
              <span class="unit">%</span>
            </template>
          </el-statistic>
        </el-card>
      </el-col>
    </el-row>

    <!-- 筛选栏 -->
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="filterForm" class="filter-form">
        <el-form-item label="异常类型">
          <el-select v-model="filterForm.type" placeholder="全部类型" clearable style="width: 180px">
            <el-option label="代签" value="PROXY" />
            <el-option label="幽灵占座" value="GHOST" />
            <el-option label="异常考勤" value="ABNORMAL_SCHEDULE" />
            <el-option label="信用下降" value="CREDIT_DECLINE" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filterForm.status" placeholder="全部状态" clearable style="width: 130px">
            <el-option label="待处理" value="PENDING" />
            <el-option label="已确认" value="CONFIRMED" />
            <el-option label="已驳回" value="REJECTED" />
            <el-option label="已忽略" value="IGNORED" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="filterForm.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 260px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon> 查询
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 预警卡片列表 -->
    <div v-if="cardList.length > 0" class="alert-cards">
      <el-card
        v-for="item in cardList"
        :key="item.id"
        shadow="hover"
        class="alert-card"
        @click="openDetail(item.id)"
      >
        <div class="card-header">
          <div class="card-header-left">
            <el-tag :color="anomalyColor(item.anomalyType)" effect="dark" size="small">
              {{ anomalyTypeLabel(item.anomalyType) }}
            </el-tag>
            <span class="card-user">{{ item.userName }}</span>
            <span class="card-student-no">{{ item.studentNo }}</span>
          </div>
          <div class="card-score" :class="scoreLevelClass(item.anomalyScore)">
            {{ item.anomalyScore }}%
          </div>
        </div>
        <div class="card-body">
          <p class="card-feature">{{ item.featureDescription }}</p>
          <p class="card-time">检测时间：{{ item.detectedAt }}</p>
        </div>
        <div class="card-footer" @click.stop>
          <template v-if="item.status === 'PENDING'">
            <el-button size="small" type="danger" @click="quickReview(item, 'CONFIRM')">确认</el-button>
            <el-button size="small" type="success" @click="quickReview(item, 'REJECT')">驳回</el-button>
            <el-button size="small" @click="quickReview(item, 'IGNORE')">忽略</el-button>
          </template>
          <el-tag v-else :type="statusTagType(item.status)" size="small">
            {{ statusLabel(item.status) }}
          </el-tag>
        </div>
      </el-card>
    </div>

    <!-- 空状态 -->
    <el-empty v-else-if="!loading" description="暂无预警数据" />

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-wrap">
      <el-icon class="is-loading" :size="30"><Loading /></el-icon>
      <p>加载中...</p>
    </div>

    <!-- 分页 -->
    <div v-if="pagination.total > 0" class="pagination-wrap">
      <el-pagination
        v-model:current-page="pagination.page"
        v-model:page-size="pagination.size"
        :total="pagination.total"
        :page-sizes="[12, 24, 48]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @size-change="handleSearch"
        @current-change="handleSearch"
      />
    </div>

    <!-- 详情弹窗 -->
    <el-dialog
      v-model="detailVisible"
      title="AI预警详情"
      width="750px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div v-if="detailLoading" class="dialog-loading">
        <el-icon class="is-loading" :size="30"><Loading /></el-icon>
        <p>加载中...</p>
      </div>
      <template v-else-if="detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="用户姓名">{{ detail.userName }}</el-descriptions-item>
          <el-descriptions-item label="学号">{{ detail.studentNo }}</el-descriptions-item>
          <el-descriptions-item label="异常类型">
            <el-tag :color="anomalyColor(detail.anomalyType)" effect="dark" size="small">
              {{ anomalyTypeLabel(detail.anomalyType) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="异常分数">
            <span :class="scoreLevelClass(detail.anomalyScore)" class="score-text">{{ detail.anomalyScore }}%</span>
          </el-descriptions-item>
          <el-descriptions-item label="自习室">{{ detail.roomName }}</el-descriptions-item>
          <el-descriptions-item label="座位号">{{ detail.seatNo }}</el-descriptions-item>
          <el-descriptions-item label="特征描述" :span="2">{{ detail.featureDescription }}</el-descriptions-item>
          <el-descriptions-item label="检测时间">{{ detail.detectedAt }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusTagType(detail.status)" size="small">
              {{ statusLabel(detail.status) }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>

        <!-- 特征贡献图 -->
        <div v-if="detail.featureContributions?.length" class="feature-chart">
          <el-divider content-position="left">特征贡献度</el-divider>
          <v-chart :option="featureChartOption" autoresize style="height: 240px" />
        </div>

        <!-- 审核记录 -->
        <div v-if="detail.reviewComment" class="reviewed-section">
          <el-divider content-position="left">审核记录</el-divider>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="审核意见">{{ detail.reviewComment }}</el-descriptions-item>
            <el-descriptions-item label="审核人">{{ detail.reviewedBy }}</el-descriptions-item>
            <el-descriptions-item label="审核时间">{{ detail.reviewedAt }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 审核操作 -->
        <div v-if="detail.status === 'PENDING'" class="review-section">
          <el-divider content-position="left">审核操作</el-divider>
          <el-input
            v-model="reviewComment"
            type="textarea"
            :rows="3"
            placeholder="请输入审核意见"
            maxlength="500"
            show-word-limit
          />
          <div class="review-actions">
            <el-button type="danger" @click="handleReview('CONFIRM')" :loading="reviewLoading">确认违规</el-button>
            <el-button type="success" @click="handleReview('REJECT')" :loading="reviewLoading">驳回</el-button>
            <el-button @click="handleReview('IGNORE')" :loading="reviewLoading">忽略</el-button>
          </div>
        </div>
      </template>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import 'echarts'
import {
  getAnomalyList,
  getAnomalyDetail,
  reviewAnomaly,
  getAlertStats,
  type AnomalyRecord,
  type AnomalyDetail,
  type AlertStats
} from '@/api/ai'

use([CanvasRenderer, BarChart, GridComponent, TooltipComponent])

const filterForm = reactive({
  type: '',
  status: '',
  dateRange: [] as string[]
})

const cardList = ref<AnomalyRecord[]>([])
const loading = ref(false)

const pagination = reactive({
  page: 1,
  size: 12,
  total: 0
})

const alertStats = reactive<AlertStats>({
  pending: 0,
  detectedToday: 0,
  confirmedCount: 0,
  accuracy: 0
})

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<AnomalyDetail | null>(null)
const reviewComment = ref('')
const reviewLoading = ref(false)

let pollTimer: ReturnType<typeof setInterval> | null = null

function anomalyTypeLabel(type: string): string {
  const map: Record<string, string> = {
    PROXY: '代签',
    GHOST: '幽灵占座',
    ABNORMAL_SCHEDULE: '异常考勤',
    CREDIT_DECLINE: '信用下降'
  }
  return map[type] || type
}

function anomalyColor(type: string): string {
  const map: Record<string, string> = {
    PROXY: '#a855f7',
    GHOST: '#8b0000',
    ABNORMAL_SCHEDULE: '#e6a23c',
    CREDIT_DECLINE: '#f56c6c'
  }
  return map[type] || '#909399'
}

function statusLabel(status: string): string {
  const map: Record<string, string> = {
    PENDING: '待处理',
    CONFIRMED: '已确认',
    REJECTED: '已驳回',
    IGNORED: '已忽略'
  }
  return map[status] || status
}

function statusTagType(status: string): 'warning' | 'danger' | 'info' | '' {
  const map: Record<string, 'warning' | 'danger' | 'info' | ''> = {
    PENDING: 'warning',
    CONFIRMED: 'danger',
    REJECTED: 'info',
    IGNORED: ''
  }
  return map[status] || ''
}

function scoreLevelClass(score: number): string {
  if (score >= 80) return 'score-danger'
  if (score >= 60) return 'score-warning'
  return 'score-normal'
}

const featureChartOption = computed(() => {
  if (!detail.value?.featureContributions?.length) return {}
  const features = [...detail.value.featureContributions]
    .sort((a, b) => a.contribution - b.contribution)
  return {
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (params: any) => {
        const p = params[0]
        return `${p.name}<br/>贡献度: ${p.value}`
      }
    },
    grid: { left: 130, right: 60, top: 10, bottom: 20 },
    xAxis: {
      type: 'value',
      name: '贡献度',
      axisLabel: { color: '#666' },
      splitLine: { lineStyle: { color: '#eee' } }
    },
    yAxis: {
      type: 'category',
      data: features.map((f) => f.feature),
      axisLabel: { color: '#333' }
    },
    series: [
      {
        type: 'bar',
        data: features.map((f) => ({
          value: f.contribution,
          itemStyle: {
            color: f.contribution > 0.5 ? '#f56c6c' : f.contribution > 0.3 ? '#e6a23c' : '#409eff',
            borderRadius: [0, 4, 4, 0]
          }
        })),
        barMaxWidth: 28
      }
    ]
  }
})

async function fetchData() {
  loading.value = true
  try {
    const params: any = {
      page: pagination.page,
      size: pagination.size
    }
    if (filterForm.type) params.type = filterForm.type
    if (filterForm.status) params.status = filterForm.status
    if (filterForm.dateRange?.length === 2) {
      params.startDate = filterForm.dateRange[0]
      params.endDate = filterForm.dateRange[1]
    }
    const result = await getAnomalyList(params)
    cardList.value = result.records || []
    pagination.total = result.total || 0
  } finally {
    loading.value = false
  }
}

async function fetchStats() {
  try {
    const stats = await getAlertStats()
    Object.assign(alertStats, stats)
  } catch {
    // handled by interceptor
  }
}

function handleSearch() {
  pagination.page = 1
  fetchData()
}

function handleReset() {
  filterForm.type = ''
  filterForm.status = ''
  filterForm.dateRange = []
  pagination.page = 1
  fetchData()
}

async function openDetail(id: number) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  reviewComment.value = ''
  try {
    detail.value = await getAnomalyDetail(id)
  } finally {
    detailLoading.value = false
  }
}

async function handleReview(action: 'CONFIRM' | 'REJECT' | 'IGNORE') {
  if (!detail.value) return
  reviewLoading.value = true
  try {
    await reviewAnomaly(detail.value.id, { action, comment: reviewComment.value })
    const labelMap: Record<string, string> = { CONFIRM: '已确认违规', REJECT: '已驳回', IGNORE: '已忽略' }
    ElMessage.success(labelMap[action])
    detailVisible.value = false
    fetchData()
    fetchStats()
  } finally {
    reviewLoading.value = false
  }
}

async function quickReview(item: AnomalyRecord, action: 'CONFIRM' | 'REJECT' | 'IGNORE') {
  try {
    await reviewAnomaly(item.id, { action, comment: '' })
    const labelMap: Record<string, string> = { CONFIRM: '已确认违规', REJECT: '已驳回', IGNORE: '已忽略' }
    ElMessage.success(labelMap[action])
    fetchData()
    fetchStats()
  } catch {
    // handled by interceptor
  }
}

onMounted(() => {
  fetchData()
  fetchStats()
  pollTimer = setInterval(() => {
    fetchData()
    fetchStats()
  }, 60000)
})

onUnmounted(() => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
})
</script>

<style scoped>
.ai-alert {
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

.stat-card-warning :deep(.el-statistic__number) {
  color: #e6a23c;
}

.stat-card-danger :deep(.el-statistic__number) {
  color: #f56c6c;
}

.stat-card-success :deep(.el-statistic__number) {
  color: #67c23a;
}

.unit {
  font-size: 16px;
  color: #909399;
}

.filter-card {
  margin-bottom: 16px;
}

.filter-form {
  display: flex;
  flex-wrap: wrap;
}

.filter-form :deep(.el-form-item) {
  margin-bottom: 0;
}

/* Alert Cards */
.alert-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(380px, 1fr));
  gap: 16px;
  margin-bottom: 16px;
}

.alert-card {
  cursor: pointer;
  transition: box-shadow 0.3s, transform 0.2s;
}

.alert-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.12);
  transform: translateY(-2px);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.card-header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-user {
  font-weight: 500;
  color: #303133;
}

.card-student-no {
  color: #909399;
  font-size: 13px;
}

.card-score {
  font-size: 20px;
  font-weight: bold;
}

.score-danger {
  color: #f56c6c;
}

.score-warning {
  color: #e6a23c;
}

.score-normal {
  color: #409eff;
}

.card-body {
  margin-bottom: 12px;
}

.card-feature {
  color: #606266;
  font-size: 14px;
  margin-bottom: 6px;
  line-height: 1.5;
}

.card-time {
  color: #909399;
  font-size: 12px;
}

.card-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  border-top: 1px solid #ebeef5;
  padding-top: 10px;
}

.loading-wrap {
  text-align: center;
  padding: 60px 0;
  color: #909399;
}

.loading-wrap p {
  margin-top: 10px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
}

.dialog-loading {
  text-align: center;
  padding: 40px;
  color: #909399;
}

.dialog-loading p {
  margin-top: 10px;
}

.score-text {
  font-weight: bold;
  font-size: 16px;
}

.feature-chart {
  margin-top: 16px;
}

.reviewed-section {
  margin-top: 16px;
}

.review-section {
  margin-top: 16px;
}

.review-actions {
  margin-top: 12px;
  display: flex;
  gap: 12px;
}
</style>
