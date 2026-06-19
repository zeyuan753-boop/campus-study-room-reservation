<template>
  <div class="room-manage">
    <!-- 操作栏 -->
    <el-card shadow="never" class="toolbar-card">
      <div class="toolbar">
        <el-button type="primary" @click="openAddDialog">
          <el-icon><Plus /></el-icon> 添加自习室
        </el-button>
        <div class="toolbar-right">
          <el-input
            v-model="keyword"
            placeholder="搜索自习室名称..."
            clearable
            style="width: 240px"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          >
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
        </div>
      </div>
    </el-card>

    <!-- 数据表格 -->
    <el-card shadow="never" class="table-card">
      <el-table :data="tableData" stripe v-loading="loading" empty-text="暂无自习室数据">
        <el-table-column prop="name" label="自习室名称" min-width="150" />
        <el-table-column prop="campus" label="校区" width="100" />
        <el-table-column prop="building" label="楼栋" width="120" />
        <el-table-column prop="floor" label="楼层" width="80" align="center" />
        <el-table-column label="总座位/可用座位" width="140" align="center">
          <template #default="{ row }">
            <span>{{ row.totalSeats }} / </span>
            <span class="available-seats">{{ row.availableSeats ?? row.totalSeats }}</span>
          </template>
        </el-table-column>
        <el-table-column label="设施" min-width="180">
          <template #default="{ row }">
            <el-tag
              v-for="facility in row.facilities"
              :key="facility"
              :type="facilityTagType(facility)"
              size="small"
              effect="plain"
              class="facility-tag"
            >
              {{ facilityLabel(facility) }}
            </el-tag>
            <span v-if="!row.facilities?.length" class="no-facility">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">
              {{ roomStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEditDialog(row)">编辑</el-button>
            <el-button
              link
              :type="row.status === 1 ? 'warning' : 'success'"
              @click="handleToggleStatus(row)"
            >
              {{ row.status === 1 ? '关闭' : '开放' }}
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
          @size-change="fetchData"
          @current-change="fetchData"
        />
      </div>
    </el-card>

    <!-- 添加/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑自习室' : '添加自习室'"
      width="600px"
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="90px"
      >
        <el-form-item label="自习室名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入自习室名称" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="所属校区" prop="campus">
          <el-select v-model="formData.campus" placeholder="请选择校区" style="width: 100%">
            <el-option label="主校区" value="主校区" />
            <el-option label="东校区" value="东校区" />
            <el-option label="西校区" value="西校区" />
          </el-select>
        </el-form-item>
        <el-form-item label="所在楼栋" prop="building">
          <el-input v-model="formData.building" placeholder="请输入楼栋名称" />
        </el-form-item>
        <el-form-item label="楼层" prop="floor">
          <el-input-number v-model="formData.floor" :min="1" :max="99" style="width: 160px" />
        </el-form-item>
        <el-form-item label="总座位数" prop="totalSeats">
          <el-input-number v-model="formData.totalSeats" :min="1" :max="9999" style="width: 160px" />
        </el-form-item>
        <el-form-item label="设施配置" prop="facilities">
          <el-checkbox-group v-model="formData.facilities">
            <el-checkbox label="WIFI" border size="small">WiFi</el-checkbox>
            <el-checkbox label="AC" border size="small">空调</el-checkbox>
            <el-checkbox label="POWER" border size="small">电源插座</el-checkbox>
            <el-checkbox label="LIGHT" border size="small">护眼灯</el-checkbox>
            <el-checkbox label="LOCKER" border size="small">储物柜</el-checkbox>
            <el-checkbox label="WATER" border size="small">饮水机</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="formData.description"
            type="textarea"
            :rows="3"
            placeholder="请输入自习室描述"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
          {{ isEdit ? '保存修改' : '确认添加' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { getRoomList, createRoom, updateRoom, deleteRoom, type RoomFormData } from '@/api/room'

const keyword = ref('')
const tableData = ref<any[]>([])
const loading = ref(false)

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0
})

const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref<number | null>(null)
const submitLoading = ref(false)
const formRef = ref<FormInstance>()

const formData = reactive<RoomFormData>({
  name: '',
  campus: '主校区',
  building: '',
  floor: 1,
  totalSeats: 50,
  facilities: [],
  description: ''
})

const formRules: FormRules = {
  name: [{ required: true, message: '请输入自习室名称', trigger: 'blur' }],
  campus: [{ required: true, message: '请选择校区', trigger: 'change' }],
  building: [{ required: true, message: '请输入楼栋名称', trigger: 'blur' }],
  floor: [{ required: true, message: '请输入楼层', trigger: 'blur' }],
  totalSeats: [{ required: true, message: '请输入总座位数', trigger: 'blur' }]
}

function facilityTagType(fac: string): 'success' | 'warning' | '' {
  const map: Record<string, 'success' | 'warning' | ''> = {
    WIFI: '',
    AC: 'success',
    POWER: 'warning',
    LIGHT: '',
    LOCKER: 'success',
    WATER: ''
  }
  return map[fac] || ''
}

function facilityLabel(fac: string): string {
  const map: Record<string, string> = {
    WIFI: 'WiFi',
    AC: '空调',
    POWER: '电源',
    LIGHT: '护眼灯',
    LOCKER: '储物柜',
    WATER: '饮水机'
  }
  return map[fac] || fac
}

function roomStatusLabel(status: number): string {
  const map: Record<string, string> = {
    1: '开放',
    2: '关闭',
    3: '维护'
  }
  return map[status] || status
}

function statusTagType(status: number): 'success' | 'danger' | 'warning' | '' {
  const map: Record<string, 'success' | 'danger' | 'warning' | ''> = {
    1: 'success',
    2: 'danger',
    3: 'warning'
  }
  return map[status] || ''
}

async function fetchData() {
  loading.value = true
  try {
    const result = await getRoomList({
      page: pagination.page,
      size: pagination.size,
      keyword: keyword.value || undefined
    })
    tableData.value = Array.isArray(result) ? result : (result.records || [])
    pagination.total = result.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
  fetchData()
}

function resetForm() {
  formData.name = ''
  formData.campus = '主校区'
  formData.building = ''
  formData.floor = 1
  formData.totalSeats = 50
  formData.facilities = []
  formData.description = ''
}

function openAddDialog() {
  isEdit.value = false
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEditDialog(row: any) {
  isEdit.value = true
  editingId.value = row.id
  formData.name = row.name
  formData.campus = row.campus
  formData.building = row.building
  formData.floor = row.floor
  formData.totalSeats = row.totalSeats
  formData.facilities = Array.isArray(row.facilities) ? [...row.facilities] : []
  formData.description = row.description || ''
  dialogVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  submitLoading.value = true
  try {
    if (isEdit.value && editingId.value) {
      await updateRoom(editingId.value, { ...formData })
      ElMessage.success('修改成功')
    } else {
      await createRoom({ ...formData })
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
  } finally {
    submitLoading.value = false
  }
}

async function handleToggleStatus(row: any) {
  const newStatus = row.status === 1 ? 2 : 1
  const actionLabel = newStatus === 1 ? "开放" : "关闭"
  try {
    await updateRoom(row.id, { status: newStatus } as any)
    ElMessage.success(`已${actionLabel}`)
    fetchData()
  } catch { ElMessage.error("操作失败") }
}

async function handleDelete(row: any) {
  try {
    await ElMessageBox.confirm(`确认删除自习室「${row.name}」吗？此操作不可恢复！`, "危险操作", { confirmButtonText: "确认删除", cancelButtonText: "取消", type: "error" })
    await deleteRoom(row.id)
    ElMessage.success("删除成功")
    fetchData()
  } catch {}
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.room-manage {
  max-width: 1400px;
}

.toolbar-card {
  margin-bottom: 16px;
}

.toolbar {
  display: flex;
  align-items: center;
}

.toolbar-right {
  margin-left: auto;
}

.table-card {
  margin-bottom: 16px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.available-seats {
  color: #67c23a;
  font-weight: 500;
}

.facility-tag {
  margin-right: 4px;
  margin-bottom: 2px;
}

.no-facility {
  color: #c0c4cc;
}
</style>
