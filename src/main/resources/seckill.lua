-- 获取参数
local seckillPassword = ARGV[1]
local deviceId = ARGV[2]
local timestampMs = ARGV[3]  -- 时间戳（毫秒，用于ZSet排序）
local timestampStr = ARGV[4]  -- 完整的ISO 8601时间戳字符串（保留微秒精度）

-- 构建Redis键
local stockKey = 'seckill:amount:' .. seckillPassword
local orderKey = 'seckill:order:' .. seckillPassword
local successKey = 'seckill:success:' .. seckillPassword
local timestampHashKey = 'seckill:timestamp:' .. seckillPassword  -- 存储完整时间戳的Hash

-- 检查库存是否存在
local stock = redis.call('get', stockKey)
if stock == false or stock == nil then
    return 3  -- 库存不存在
end

-- 检查库存是否充足
if tonumber(stock) <= 0 then
    return 1  -- 库存不足
end

-- 检查设备是否已经抢过
if redis.call('sismember', orderKey, deviceId) == 1 then
    return 2  -- 已经抢过
end

-- 原子性操作：减库存、记录订单、写入成功结果（四个操作必须原子）
redis.call('decr', stockKey)
redis.call('sadd', orderKey, deviceId)
redis.call('zadd', successKey, timestampMs, deviceId)  -- 用毫秒排序
redis.call('hset', timestampHashKey, deviceId, timestampStr)  -- 存储完整时间戳字符串

-- 返回成功
return 0