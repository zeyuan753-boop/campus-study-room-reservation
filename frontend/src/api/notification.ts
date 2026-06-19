import request from '@/utils/request'

/** 获取我的通知列表 */
export function getMyNotifications(params: { page?: number; size?: number; status?: number }) {
  return request.get('/notifications/my', { params })
}

/** 获取未读通知数量 */
export function getUnreadCount() {
  return request.get('/notifications/unread-count')
}

/** 标记单条已读 */
export function markAsRead(id: number) {
  return request.put(`/notifications/${id}/read`)
}

/** 全部标记已读 */
export function markAllRead() {
  return request.put('/notifications/read-all')
}
