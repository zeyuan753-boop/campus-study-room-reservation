import request from '@/utils/request'

export function createReservation(data: {
  userId: number; roomId: number; seatId: number
  date: string; startTime: string; endTime: string
}) {
  return request.post('/reservations', data)
}

export function cancelReservation(id: number, userId: number) {
  return request.delete(`/reservations/${id}`, { params: { userId } })
}

export function getMyReservations(userId: number, page = 1, size = 10) {
  return request.get('/reservations/my', { params: { userId, page, size } }).then((res: any) => res?.records ?? res ?? [])
}

export function getAIRecommend(params: { userId: number; lat?: number; lng?: number }) {
  return request.get('/ai/recommend', { params })
}
