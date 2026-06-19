import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: () => import('@/views/LayoutView.vue'),
      redirect: '/home',
      children: [
        { path: '/home', name: 'Home', component: () => import('@/views/HomeView.vue'), meta: { title: '首页' } },
        { path: '/rooms', name: 'Rooms', component: () => import('@/views/RoomListView.vue'), meta: { title: '自习室' } },
        { path: '/rooms/:id', name: 'RoomDetail', component: () => import('@/views/RoomDetailView.vue'), meta: { title: '自习室详情' } },
        { path: '/my-reservations', name: 'MyReservations', component: () => import('@/views/MyReservationsView.vue'), meta: { title: '我的预约' } },
        { path: '/profile', name: 'Profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '个人中心' } },
      ]
    },
    { path: '/login', name: 'Login', component: () => import('@/views/LoginView.vue'), meta: { title: '登录' } },
    { path: '/register', name: 'Register', component: () => import('@/views/RegisterView.vue'), meta: { title: '注册' } },
    {
      path: '/admin',
      component: () => import('@/views/admin/AdminLayout.vue'),
      meta: { requiresAuth: true, role: 'admin' },
      children: [
        { path: '', name: 'Dashboard', component: () => import('@/views/admin/DashboardView.vue'), meta: { title: '数据看板' } },
        { path: 'violations', name: 'Violations', component: () => import('@/views/admin/ViolationListView.vue'), meta: { title: '违规管理' } },
        { path: 'rooms', name: 'AdminRooms', component: () => import('@/views/admin/RoomManageView.vue'), meta: { title: '自习室管理' } },
        { path: 'ai-alerts', name: 'AiAlerts', component: () => import('@/views/admin/AiAlertView.vue'), meta: { title: 'AI预警' } },
      ]
    }
  ]
})

// 路由守卫
router.beforeEach((to, _from, next) => {
  document.title = (to.meta.title as string) ? `${to.meta.title} - 校园自习室预约系统` : '校园自习室预约系统'
  const token = localStorage.getItem('access_token')
  if (to.meta.requiresAuth && !token) {
    next({ name: 'Login', query: { redirect: to.fullPath } })
  } else {
    next()
  }
})

export default router
