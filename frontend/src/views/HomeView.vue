<template>
  <div class="home">
    <!-- 搜索区域 -->
    <div class="search-section">
      <h1>找到你的专属自习空间</h1>
      <p class="subtitle">实时查看校园自习室空闲状态，一键预约</p>
      <div class="search-bar">
        <el-input v-model="keyword" placeholder="搜索自习室名称..." size="large" clearable @keyup.enter="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="campus" placeholder="选择校区" size="large" clearable style="width: 180px">
          <el-option label="主校区" value="主校区" /><el-option label="东校区" value="东校区" /><el-option label="西校区" value="西校区" />
        </el-select>
        <el-button type="primary" size="large" @click="search">搜索</el-button>
      </div>
    </div>

    <!-- AI推荐区域 -->
    <div v-if="auth.isLoggedIn && recommendations.length" class="section">
      <div class="section-header">
        <h2>🤖 AI 智能推荐</h2>
        <span class="tag">基于你的使用习惯</span>
      </div>
      <div class="room-grid">
        <RoomCard v-for="room in recommendations" :key="room.roomId||room.id" :room="room" @click="$router.push(`/rooms/${room.roomId||room.id}`)" />
      </div>
    </div>

    <!-- 推荐自习室 -->
    <div class="section">
      <div class="section-header">
        <h2>🏫 热门自习室</h2>
      </div>
      <div class="room-grid">
        <RoomCard v-for="room in rooms" :key="room.id" :room="room" @click="$router.push(`/rooms/${room.id}`)" />
      </div>
      <div v-if="loading" class="loading"><el-icon class="is-loading"><Loading /></el-icon> 加载中...</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getRoomList, getAIRecommend } from '@/api/room'
import { useAuthStore } from '@/stores/useAuthStore'
import RoomCard from '@/components/RoomCard.vue'

const auth = useAuthStore()
const keyword = ref('')
const campus = ref('')
const rooms = ref<any[]>([])
const recommendations = ref<any[]>([])
const loading = ref(false)

async function search() {
  loading.value = true
  try {
    rooms.value = await getRoomList({ keyword: keyword.value, campus: campus.value })
  } finally { loading.value = false }
}

onMounted(async () => {
  loading.value = true
  try {
    rooms.value = await getRoomList({ page: 1, size: 12 })
    if (auth.isLoggedIn) {
      recommendations.value = await getAIRecommend({ userId: auth.getUserId() })
    }
  } finally { loading.value = false }
})
</script>

<style scoped>
.home { max-width: 1200px; margin: 0 auto; }
.search-section { text-align: center; padding: 48px 0 32px; }
.search-section h1 { font-size: 32px; color: #303133; margin-bottom: 8px; }
.subtitle { color: #909399; font-size: 16px; margin-bottom: 24px; }
.search-bar { display: flex; gap: 12px; max-width: 700px; margin: 0 auto; }
.section { margin-top: 40px; }
.section-header { display: flex; align-items: center; gap: 12px; margin-bottom: 20px; }
.section-header h2 { font-size: 22px; }
.tag { background: #ecf5ff; color: #409eff; padding: 2px 10px; border-radius: 4px; font-size: 13px; }
.room-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); gap: 20px; }
.loading { text-align: center; padding: 40px; color: #909399; }
</style>
