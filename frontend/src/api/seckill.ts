import { request } from './request'
import type { CreateSeckillParams, QuerySeckillParams, SeckillResult, ApiResponse } from '@/types'

/**
 * 创建抢答活动
 */
export const createSeckillApi = (data: CreateSeckillParams): Promise<ApiResponse<any>> => {
  const { randomSeconds, ...bodyData } = data
  return request.post('/seckill/set', bodyData, {
    params: { randomSeconds }
  })
}

/**
 * 查询抢答结果
 */
export const querySeckillResultApi = (params: QuerySeckillParams): Promise<ApiResponse<SeckillResult[]>> => {
  return request.get('/seckill/getResult', {
    params
  })
}

