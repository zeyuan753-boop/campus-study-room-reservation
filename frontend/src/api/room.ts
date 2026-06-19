import request from '@/utils/request'

export interface RoomQuery {
  campus?: string
  building?: string
  keyword?: string
  facilities?: string[]
  page?: number
  size?: number
}

export function getRoomList(params: RoomQuery) {
  return request.get('/rooms', { params }).then((res: any) => res?.records ?? res ?? [])
}

export function getRoomDetail(id: number) {
  return request.get(`/rooms/${id}`)
}

export function getRoomSeats(roomId: number) {
  return request.get(`/rooms/${roomId}/seats`)
}

export interface RoomFormData {
  name: string
  campus: string
  building: string
  floor: number
  totalSeats: number
  facilities: string[]
  description: string
}

export function createRoom(data: RoomFormData) {
  return request.post('/rooms', data)
}

export function updateRoom(id: number, data: Partial<RoomFormData>) {
  return request.put(`/rooms/${id}`, data)
}

export function deleteRoom(id: number) {
  return request.delete(`/rooms/${id}`)
}

export function getAIRecommend(params: {
  userId: number
  lat?: number
  lng?: number
  date?: string
  startTime?: string
  endTime?: string
}) {
  return request.get('/ai/recommend', { params })
}
