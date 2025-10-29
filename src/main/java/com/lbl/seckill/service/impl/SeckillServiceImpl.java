package com.lbl.seckill.service.impl;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.lbl.seckill.bean.entity.Result;
import com.lbl.seckill.bean.entity.Seckill;
import com.lbl.seckill.bean.vo.SeckillResultVO;
import com.lbl.seckill.mapper.SeckillMapper;
import com.lbl.seckill.service.SeckillService;
import com.lbl.seckill.service.WebSocketService;
import com.lbl.seckill.util.RedisConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * @ClassName: SeckillServiceImpl
 * @Description:
 * @Author: lbl
 * @Date: 2025/10/27 13:16
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@Service
@Slf4j
public class SeckillServiceImpl implements SeckillService {

    @Autowired
    private SeckillMapper seckillMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private WebSocketService webSocketService;
    @Autowired
    @Qualifier("taskExecutor")
    private Executor taskExecutor;

    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;

    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setResultType(Long.class);
        SECKILL_SCRIPT.setLocation(new ClassPathResource("seckill.lua"));
    }

    @Override
    public void seckill(String msg) throws Exception {
        try {
            /* 1. 基础校验 */
            if (msg == null || msg.trim().isEmpty()) {
                throw new IllegalArgumentException("抢答消息不能为空");
            }

            JSONObject json = JSONUtil.parseObj(msg);
            int deviceId = json.getInt("deviceId");
            int password = json.getInt("seckillPassword");
            String timestampStr = json.getStr("timestamp");

            String string = stringRedisTemplate.opsForValue().get(RedisConstants.SECKILL_START_KEY + password);
            if (string == null) {
                throw new IllegalArgumentException("deviceId:"+deviceId+"请求抢答的"+password+"还未开始");
            }

            /* 解析时间戳 */
            Instant instant = Instant.parse(timestampStr); // 支持纳秒
            // ZSet score使用毫秒（double精度安全），但保留完整timestamp字符串
            long timestampMs = instant.toEpochMilli();

            if (timestampMs <= 0) {
                throw new IllegalArgumentException("参数非法");
            }
            // 将完整的timestamp字符串存储到额外的Hash中，用于精确显示
            String timestampKey = RedisConstants.SECKILL_SUCCESS_KEY + password;


            log.info("请求抢答，deviceId:{}, password:{}, 原时间戳:{}, 毫秒score:{}",
                    deviceId, password, timestampStr, timestampMs);

            /* 2. 执行 Lua（包含ZSet写入，保证原子性）*/
            Long result = stringRedisTemplate.execute(SECKILL_SCRIPT, Collections.emptyList(),
                    String.valueOf(password), String.valueOf(deviceId), String.valueOf(timestampMs), timestampStr);

            if (result == null) {
                throw new RuntimeException("Lua 脚本执行失败");
            }

            /* 3. 根据返回码处理 */
            switch (result.intValue()) {
                case 0 -> { // 抢到（Lua已完成所有写入，包括ZSet）
                    log.info("抢答成功，deviceId:{}, 时间戳:{}", deviceId, timestampStr);
                    
                    // 异步推送实时结果到WebSocket，不阻塞抢答主流程
                    webSocketService.asyncPushSeckillResults(password);
                }
                case 1 -> log.warn("库存不足，deviceId:{}", deviceId);
                case 2 -> log.warn("已抢过，deviceId:{}", deviceId);
                case 3 -> throw new IllegalStateException("抢答活动不存在");
                default -> throw new IllegalStateException("未知错误码：" + result);
            }

        } catch (Exception e) {
            log.error("抢答处理异常, msg:{}", msg, e);
            throw e;
        }
    }

    @Override
    public Result getResult(String seckillPassword) {
        try {
            // 参数验证
            if (seckillPassword == null || seckillPassword.trim().isEmpty()) {
                log.error("抢答密码为空");
                return Result.error("抢答密码不能为空");
            }

            log.info("查询抢答结果，seckillPassword: {}", seckillPassword);

            List<SeckillResultVO> list = new ArrayList<>();
            
            // 1. 先从Redis查询
            Set<ZSetOperations.TypedTuple<String>> tuples =
                    stringRedisTemplate.opsForZSet().rangeWithScores(
                            RedisConstants.SECKILL_SUCCESS_KEY + seckillPassword,
                            0, -1);

            if (tuples != null && !tuples.isEmpty()) {
                // Redis有数据，构建结果并持久化到MySQL
                String timestampHashKey = RedisConstants.SECKILL_SUCCESS_KEY + seckillPassword;
                String timestampKey = "seckill:timestamp:" + seckillPassword;
                
                for (ZSetOperations.TypedTuple<String> t : tuples) {
                    SeckillResultVO vo = new SeckillResultVO();
                    String deviceId = t.getValue();
                    vo.setDeviceId(deviceId);
                    
                    // 从Hash中获取完整的时间戳字符串（保留微秒精度）
                    String fullTimestamp = stringRedisTemplate.opsForHash().get(timestampKey, deviceId) != null 
                        ? stringRedisTemplate.opsForHash().get(timestampKey, deviceId).toString()
                        : null;
                    
                    if (fullTimestamp != null) {
                        vo.setTimestamp(fullTimestamp);
                    } else {
                        // 降级：从毫秒score恢复（只有毫秒精度）
                        long timestampMs = t.getScore().longValue();
                        vo.setTimestamp(Instant.ofEpochMilli(timestampMs).toString());
                    }
                    list.add(vo);
                }
                
                // 异步持久化到MySQL（不阻塞查询，使用专用线程池）
                final List<SeckillResultVO> finalList = list;
                CompletableFuture.runAsync(() -> {
                    try {
                        String jsonResult = JSONUtil.toJsonStr(finalList);
                        seckillMapper.setResult(seckillPassword, jsonResult);
                        log.info("抢答结果已异步持久化到MySQL，seckillPassword: {}, count: {}", seckillPassword, finalList.size());
                    } catch (Exception e) {
                        log.error("异步保存抢答结果到MySQL失败，seckillPassword: {}: {}", seckillPassword, e.getMessage(), e);
                    }
                }, taskExecutor);
                
                log.info("从Redis查询到{}个抢答结果，seckillPassword: {}", list.size(), seckillPassword);
            } else {
                // 2. Redis无数据，从MySQL查询
                log.info("Redis无数据，从MySQL查询，seckillPassword: {}", seckillPassword);
                Seckill seckill = seckillMapper.getResult(seckillPassword);
                
                if (seckill != null && seckill.getSeckillResult() != null && !seckill.getSeckillResult().isEmpty()) {
                    // 解析JSON字符串
                    list = JSONUtil.toList(seckill.getSeckillResult(), SeckillResultVO.class);
                    
                    // 回写Redis缓存（ZSet用毫秒，Hash存完整字符串）
                    if (!list.isEmpty()) {
                        String timestampKey = "seckill:timestamp:" + seckillPassword;
                        for (SeckillResultVO vo : list) {
                            Instant instant = Instant.parse(vo.getTimestamp());
                            long timestampMs = instant.toEpochMilli();
                            
                            // ZSet存毫秒用于排序
                            stringRedisTemplate.opsForZSet().add(
                                    RedisConstants.SECKILL_SUCCESS_KEY + seckillPassword,
                                    vo.getDeviceId(),
                                    timestampMs
                            );
                            
                            // Hash存完整时间戳字符串
                            stringRedisTemplate.opsForHash().put(timestampKey, vo.getDeviceId(), vo.getTimestamp());
                        }
                        log.info("从MySQL加载{}个抢答结果并回写Redis，seckillPassword: {}", list.size(), seckillPassword);
                    }
                }
            }

            return Result.success(list);
        } catch (Exception e) {
            log.error("查询抢答结果异常: {}", e.getMessage(), e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }
}
