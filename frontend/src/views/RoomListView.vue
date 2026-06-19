<template>
  <div class="room-list">
    <h2>自习室列表</h2>

    <!-- 筛选栏 -->
    <el-card class="filter-bar" shadow="never">
      <el-row :gutter="16" align="middle">
        <el-col :span="5">
          <el-select v-model="filters.campus" placeholder="选择校区" clearable size="large" style="width:100%">
            <el-option label="全部校区" value="" />
            <el-option label="主校区" value="主校区" />
            <el-option label="东校区" value="东校区" />
            <el-option label="西校区" value="西校区" />
          </el-select>
        </el-col>
        <el-col :span="5">
          <el-select v-model="filters.building" placeholder="选择教学楼" clearable size="large" style="width:100%">
            <el-option label="全部教学楼" value="" />
            <el-option label="逸夫楼" value="逸夫楼" />
            <el-option label="图书馆" value="图书馆" />
            <el-option label="教学楼A" value="教学楼A" />
            <el-option label="教学楼B" value="教学楼B" />
            <el-option label="实验楼" value="实验楼" />
          </el-select>
        </el-col>
        <el-col :span="4">
          <el-input v-model="filters.keyword" placeholder="搜索自习室..." size="large" clearable>
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
        </el-col>
        <el-col :span="6">
          <el-checkbox-group v-model="filters.facilities">
            <el-checkbox label="WIFI">WiFi</el-checkbox>
            <el-checkbox label="AC">空调</el-checkbox>
            <el-checkbox label="POWER">电源</el-checkbox>
          </el-checkbox-group>
        </el-col>
        <el-col :span="2">
          <el-button type="primary" size="large" @click="handleSearch">搜索</el-button>
        </el-col>
        <el-col :span="2">
          <el-button size="large" @click="handleReset">重置</el-button>
        </el-col>
      </el-row>
    </el-card>

    <!-- 结果统计 -->
    <div v-if="!loading" class="results-info">
      共找到 <strong>{{ total }}</strong> 间自习室
    </div>

    <!-- 加载骨架 -->
    <div v-if="loading" class="room-grid">
      <el-card v-for="i in 6" :key="i" class="skeleton-card">
        <el-skeleton :rows="3" animated />
      </el-card>
    </div>

    <!-- 空状态 -->
    <el-empty v-if="!loading && rooms.length === 0" description="没有找到符合条件的自习室" />

    <!-- 自习室网格 -->
    <div v-if="!loading && rooms.length > 0" class="room-grid">
      <RoomCard
        v-for="room in rooms"
        :key="room.id"
        :room="room"
        @click="handleRoomClick(room.id)"
      />
    </div>

    <!-- 分页 -->
    <div v-if="total > 0" class="pagination-wrap">
      <el-pagination
        v-model:current-page="pagination.page"
        :page-size="pagination.size"
        :total="total"
        layout="prev, pager, next, total"
        @current-change="handlePageChange"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getRoomList, type RoomQuery } from '@/api/room'
import RoomCard from '@/components/RoomCard.vue'

const route = useRoute()
const router = useRouter()

const rooms = ref<any[]>([])
const total = ref(0)
const loading = ref(false)

const filters = reactive<RoomQuery>({
  campus: '',
  building: '',
  keyword: '',
  facilities: []
})

const pagination = reactive({
  page: 1,
  size: 12
})

function buildParams(): RoomQuery {
  return {
    page: pagination.page,
    size: pagination.size,
    campus: filters.campus || undefined,
    building: filters.building || undefined,
    keyword: filters.keyword || undefined,
    facilities: filters.facilities && filters.facilities.length > 0 ? filters.facilities : undefined
  }
}

async function fetchRooms() {
  loading.value = true
  try {
    const params = buildParams()
    const result: any = await getRoomList(params)
    // 兼容后端返回格式：可能是 { records, total } 或直接是数组
    if (Array.isArray(result)) {
      rooms.value = result
      total.value = result.length
    } else if (result && result.records) {
      rooms.value = result.records
      total.value = result.total || 0
    } else {
      rooms.value = result || []
      total.value = (result && result.total) || rooms.value.length
    }
  } catch {
    rooms.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
  fetchRooms()
}

function handleReset() {
  filters.campus = ''
  filters.building = ''
  filters.keyword = ''
  filters.facilities = []
  pagination.page = 1
  fetchRooms()
}

function handlePageChange(page: number) {
  pagination.page = page
  fetchRooms()
}

function handleRoomClick(id: number) {
  router.push(`/rooms/${id}`)
}

onMounted(() => {
  // 从 URL 查询参数恢复筛选条件
  const query = route.query
  if (query.campus) filters.campus = query.campus as string
  if (query.building) filters.building = query.building as string
  if (query.keyword) filters.keyword = query.keyword as string
  if (query.page) pagination.page = Number(query.page) || 1
  fetchRooms()
})
</script>

<style scoped>
.room-list {
  max-width: 1200px;
  margin: 0 auto;
}
.room-list h2 {
  font-size: 24px;
  margin-bottom: 20px;
  color: #303133;
}
.filter-bar {
  margin-bottom: 16px;
}
.results-info {
  color: #909399;
  font-size: 14px;
  margin-bottom: 16px;
}
.room-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 20px;
}
.skeleton-card {
  padding: 20px;
}
.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 32px;
  padding-bottom: 24px;
}
</style>
