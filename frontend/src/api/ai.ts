import request from '@/utils/request'

export interface AnomalyQuery {
  page?: number
  size?: number
  status?: string
  type?: string
  startDate?: string
  endDate?: string
}

export interface FeatureContribution {
  feature: string
  score: number
  contribution: number
}

export interface AnomalyRecord {
  id: number
  userId: number
  userName: string
  studentNo: string
  anomalyType: string
  anomalyScore: number
  featureDescription: string
  detectedAt: string
  status: string
  featureContributions: FeatureContribution[]
}

export interface AnomalyDetail extends AnomalyRecord {
  roomName: string
  seatNo: string
  reservationInfo: any
  rawData: any
  reviewComment: string | null
  reviewedBy: string | null
  reviewedAt: string | null
}

export interface ReviewAnomalyParams {
  action: 'CONFIRM' | 'REJECT' | 'IGNORE'
  comment: string
}

export interface AlertStats {
  pending: number
  detectedToday: number
  confirmedCount: number
  accuracy: number
}

export interface RecommendQuery {
  userId: number
  lat?: number
  lng?: number
  date?: string
  startTime?: string
  endTime?: string
}

export interface BehaviorData {
  userId: number
  behaviorType: string
  targetType: string
  targetId: number
  durationMs?: number
}

/** AI 自习室智能推荐 */
export function getAIRecommend(params: RecommendQuery) {
  return request.get('/ai/recommend', { params })
}

/** 记录用户行为事件 */
export function logBehavior(data: BehaviorData) {
  return request.post('/ai/behavior', data)
}

/** 获取推荐历史 */
export function getRecommendHistory(params: { page?: number; size?: number }) {
  return request.get('/ai/recommend/history', { params })
}

/** 管理员获取AI异常检测列表 */
export function getAnomalyList(params: AnomalyQuery): Promise<{ records: AnomalyRecord[]; total: number }> {
  return request.get('/ai/anomaly/list', { params })
}

/** 管理员获取AI异常检测详情 */
export function getAnomalyDetail(id: number): Promise<AnomalyDetail> {
  return request.get(`/ai/anomaly/${id}`)
}

/** 管理员审核异常检测结果 */
export function reviewAnomaly(id: number, data: ReviewAnomalyParams): Promise<void> {
  return request.put(`/ai/anomaly/${id}/review`, data)
}

/** 获取预警统计数据 */
export function getAlertStats(): Promise<AlertStats> {
  return request.get('/ai/anomaly/stats')
}
