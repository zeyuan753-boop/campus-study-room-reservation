import request from '@/utils/request'

/** 签到 */
export function checkIn(reservationId: number) {
  return request.post('/attendance/check-in', { reservationId, latitude: 0, longitude: 0 })
}

/** 签退 */
export function checkOut(reservationId: number) {
  return request.post('/attendance/check-out', { reservationId, latitude: 0, longitude: 0 })
}

/** 获取我的考勤记录 */
export function getMyAttendance(userId: number, params?: { page?: number; size?: number }) {
  return request.get('/attendance/my', { params: { userId, ...params } })
}
