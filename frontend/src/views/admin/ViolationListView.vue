<template>
  <div class="violation-list">
    <!-- 筛选栏 -->
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="filterForm" class="filter-form">
        <el-form-item label="违规类型">
          <el-select v-model="filterForm.type" placeholder="全部类型" clearable style="width: 140px">
            <el-option label="未到场" value="NOSHOW" />
            <el-option label="迟到" value="LATE" />
            <el-option label="早退" value="EARLY_LEAVE" />
            <el-option label="代签" value="PROXY" />
            <el-option label="幽灵占座" value="GHOST" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filterForm.status" placeholder="全部状态" clearable style="width: 130px">
            <el-option label="待审核" value="PENDING" />
            <el-option label="已确认" value="CONFIRMED" />
            <el-option label="申诉中" value="APPEALED" />
            <el-option label="已驳回" value="REJECTED" />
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

    <!-- 数据表格 -->
    <el-card shadow="never" class="table-card">
      <el-table :data="tableData" stripe v-loading="loading" empty-text="暂无违规记录">
        <el-table-column prop="userName" label="用户姓名" min-width="100" />
        <el-table-column prop="studentNo" label="学号" min-width="120" />
        <el-table-column prop="roomName" label="自习室" min-width="130" show-overflow-tooltip />
        <el-table-column prop="violationType" label="违规类型" min-width="110" align="center">
          <template #default="{ row }">
            <el-tag :color="violationColor(row.violationType)" effect="dark" size="small">
              {{ violationTypeLabel(row.violationType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="180" show-overflow-tooltip />
        <el-table-column prop="deductedScore" label="扣除信用分" width="110" align="center">
          <template #default="{ row }">
            <span class="deduct-score">-{{ row.deductedScore }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="discoverySource" label="发现来源" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="sourceTagType(row.discoverySource)" size="small" effect="plain">
              {{ sourceLabel(row.discoverySource) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="时间" width="170" />
        <el-table-column label="操作" width="100" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">
              查看详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleSearch"
          @current-change="handleSearch"
        />
      </div>
    </el-card>

    <!-- 详情 / 审核弹窗 -->
    <el-dialog
      v-model="detailVisible"
      title="违规详情"
      width="700px"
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
          <el-descriptions-item label="自习室">{{ detail.roomName }}</el-descriptions-item>
          <el-descriptions-item label="座位号">{{ detail.seatId }}</el-descriptions-item>
          <el-descriptions-item label="违规类型">
            <el-tag :color="violationColor(detail.violationType)" effect="dark" size="small">
              {{ violationTypeLabel(detail.violationType) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="发现来源">
            <el-tag :type="sourceTagType(detail.discoverySource)" size="small" effect="plain">
              {{ sourceLabel(detail.discoverySource) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="扣除信用分">{{ detail.deductedScore }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusTagType(detail.status)" size="small">
              {{ statusLabel(detail.status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="描述" :span="2">{{ detail.description }}</el-descriptions-item>
          <el-descriptions-item label="时间">{{ detail.createdAt }}</el-descriptions-item>
          <el-descriptions-item label="更新时间">{{ detail.updatedAt }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.evidence" label="证据" :span="2">{{ detail.evidence }}</el-descriptions-item>
        </el-descriptions>

        <!-- 申诉信息 -->
        <div v-if="detail.appealReason" class="appeal-section">
          <el-alert type="warning" :closable="false" show-icon title="申诉信息" />
          <el-descriptions :column="1" border style="margin-top: 12px">
            <el-descriptions-item label="申诉理由">{{ detail.appealReason }}</el-descriptions-item>
            <el-descriptions-item v-if="detail.appealEvidence" label="申诉证据">{{ detail.appealEvidence }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <!-- 审核区域 -->
        <div v-if="detail.status === 'PENDING' || detail.status === 'APPEALED'" class="review-section">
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
            <el-button type="danger" @click="handleReview('CONFIRM')" :loading="reviewLoading">
              确认违规
            </el-button>
            <el-button type="success" @click="handleReview('REJECT')" :loading="reviewLoading">
              驳回
            </el-button>
          </div>
        </div>

        <!-- 已有的审核信息 -->
        <div v-if="detail.reviewComment" class="reviewed-section">
          <el-divider content-position="left">审核记录</el-divider>
          <el-descriptions :column="1" border>
            <el-descriptions-item label="审核意见">{{ detail.reviewComment }}</el-descriptions-item>
            <el-descriptions-item label="审核人">{{ detail.reviewedBy }}</el-descriptions-item>
            <el-descriptions-item label="审核时间">{{ detail.reviewedAt }}</el-descriptions-item>
          </el-descriptions>
        </div>
      </template>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getViolationList,
  getViolationDetail,
  reviewViolation,
  type ViolationRecord,
  type ViolationDetail
} from '@/api/violation'

const filterForm = reactive({
  type: '',
  status: '',
  dateRange: [] as string[]
})

const tableData = ref<ViolationRecord[]>([])
const loading = ref(false)

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<ViolationDetail | null>(null)
const reviewComment = ref('')
const reviewLoading = ref(false)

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

function violationColor(type: string): string {
  const map: Record<string, string> = {
    NOSHOW: '#f56c6c',
    LATE: '#e6a23c',
    EARLY_LEAVE: '#e6a23c',
    PROXY: '#a855f7',
    GHOST: '#8b0000'
  }
  return map[type] || '#909399'
}

function statusLabel(status: string): string {
  const map: Record<string, string> = {
    PENDING: '待审核',
    CONFIRMED: '已确认',
    APPEALED: '申诉中',
    REJECTED: '已驳回'
  }
  return map[status] || status
}

function statusTagType(status: string): 'success' | 'warning' | 'info' | 'danger' | '' {
  const map: Record<string, 'success' | 'warning' | 'info' | 'danger' | ''> = {
    PENDING: 'warning',
    CONFIRMED: 'danger',
    APPEALED: 'info',
    REJECTED: 'success'
  }
  return map[status] || ''
}

function sourceLabel(source: string): string {
  const map: Record<string, string> = {
    AUTO: '自动',
    AI: 'AI检测',
    MANUAL: '人工'
  }
  return map[source] || source
}

function sourceTagType(source: string): 'success' | 'warning' | 'info' | '' {
  const map: Record<string, 'success' | 'warning' | 'info' | ''> = {
    AUTO: '',
    AI: 'success',
    MANUAL: 'warning'
  }
  return map[source] || ''
}

async function handleSearch() {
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
    const result = await getViolationList(params)
    tableData.value = result.records || []
    pagination.total = result.total || 0
  } finally {
    loading.value = false
  }
}

function handleReset() {
  filterForm.type = ''
  filterForm.status = ''
  filterForm.dateRange = []
  pagination.page = 1
  handleSearch()
}

async function openDetail(id: number) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  reviewComment.value = ''
  try {
    detail.value = await getViolationDetail(id)
  } catch {
    // handled by interceptor
  } finally {
    detailLoading.value = false
  }
}

async function handleReview(action: 'CONFIRM' | 'REJECT') {
  if (!detail.value) return
  reviewLoading.value = true
  try {
    await reviewViolation(detail.value.id, { action, comment: reviewComment.value })
    ElMessage.success(action === 'CONFIRM' ? '已确认违规' : '已驳回')
    detailVisible.value = false
    handleSearch()
  } finally {
    reviewLoading.value = false
  }
}

onMounted(() => {
  handleSearch()
})
</script>

<style scoped>
.violation-list {
  max-width: 1400px;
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

.table-card {
  margin-bottom: 16px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.deduct-score {
  color: #f56c6c;
  font-weight: 500;
}

.dialog-loading {
  text-align: center;
  padding: 40px;
  color: #909399;
}

.dialog-loading p {
  margin-top: 10px;
}

.appeal-section {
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

.reviewed-section {
  margin-top: 16px;
}
</style>
