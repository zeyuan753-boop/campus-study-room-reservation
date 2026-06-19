import request from '@/utils/request'

export interface DashboardData {
  todayReservations: number
  yesterdayReservations: number
  currentActive: number
  todayViolations: number
  seatUtilization: number
  reservationTrend: { date: string; count: number }[]
  topRooms: { id: number; name: string; count: number; campus: string }[]
  recentViolations: {
    id: number
    userName: string
    studentNo: string
    violationType: string
    description: string
    deductedScore: number
    createdAt: string
    status: string
  }[]
}

export interface TrendQuery {
  startDate: string
  endDate: string
  type?: string
}

export interface DailySummaryQuery {
  startDate?: string
  endDate?: string
  scope?: string
}

/** 获取管理后台数据看板 */
export function getDashboard(): Promise<DashboardData> {
  return request.get('/statistics/dashboard')
}

/** 获取每日统计汇总 */
export function getDailySummary(params: DailySummaryQuery) {
  return request.get('/statistics/daily', { params })
}

/** 获取趋势数据 */
export function getTrendData(params: TrendQuery) {
  return request.get('/statistics/trend', { params })
}
