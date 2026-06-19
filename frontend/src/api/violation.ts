import request from '@/utils/request'

export interface ViolationQuery {
  page?: number
  size?: number
  status?: string
  type?: string
  startDate?: string
  endDate?: string
}

export interface ViolationRecord {
  id: number
  userName: string
  studentNo: string
  roomName: string
  violationType: string
  description: string
  deductedScore: number
  discoverySource: string
  status: string
  createdAt: string
  updatedAt: string
}

export interface ViolationDetail extends ViolationRecord {
  userId: number
  roomId: number
  seatId: number
  reservationId: number
  evidence: string
  appealReason: string | null
  appealEvidence: string | null
  reviewComment: string | null
  reviewedBy: string | null
  reviewedAt: string | null
}

export interface ReviewParams {
  action: 'CONFIRM' | 'REJECT'
  comment: string
}

export interface AppealData {
  violationId: number
  reason: string
  evidenceUrls?: string[]
}

/** 获取我的违规记录 */
export function getMyViolations(params: { page?: number; size?: number }) {
  return request.get('/violations/my', { params })
}

/** 查询违规详情 */
export function getViolationDetail(id: number): Promise<ViolationDetail> {
  return request.get(`/violations/${id}`)
}

/** 提交申诉 */
export function createAppeal(data: AppealData) {
  return request.post('/violations/appeals', data)
}

/** 管理员查询违规列表 */
export function getViolationList(params: ViolationQuery): Promise<{ records: ViolationRecord[]; total: number }> {
  return request.get('/violations', { params })
}

/** 管理员审核违规 */
export function reviewViolation(id: number, data: ReviewParams): Promise<void> {
  return request.put(`/violations/${id}/review`, data)
}
