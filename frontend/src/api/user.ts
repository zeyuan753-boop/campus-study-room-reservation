import request from '@/utils/request'

export interface UserProfile {
  id: number
  studentId: string
  username: string
  realName: string
  phone: string
  email: string
  department: string
  className: string
  role: number
  creditScore: number
}

export interface CreditLog {
  changeTime: string
  reason: string
  changeValue: number
  scoreBefore: number
  scoreAfter: number
}

/** 获取用户个人信息 */
export function getUserProfile(userId: number) {
  return request.get('/users/profile', { params: { userId } })
}

/** 更新用户个人信息 */
export function updateUserProfile(userId: number, data: {
  realName?: string
  phone?: string
  email?: string
  department?: string
  className?: string
}) {
  return request.put('/users/profile', data, { params: { userId } })
}

/** 获取信用积分变动记录 */
export function getCreditLogs(userId: number, params?: { page?: number; size?: number }) {
  return request.get('/users/credit-logs', { params: { userId, ...params } })
}
