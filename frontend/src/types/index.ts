// API响应通用结构
export interface ApiResponse<T = any> {
  code: number
  msg: string
  data: T
}

// 抢答结果项
export interface SeckillResult {
  deviceId: string
  timestamp: string
}

// 创建抢答活动参数
export interface CreateSeckillParams {
  seckillPassword: number
  amount: number
  randomSeconds: number
}

// 查询抢答结果参数
export interface QuerySeckillParams {
  seckillPassword: number
}

