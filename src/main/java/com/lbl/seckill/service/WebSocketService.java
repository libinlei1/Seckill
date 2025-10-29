package com.lbl.seckill.service;

import com.lbl.seckill.bean.vo.SeckillResultVO;
import com.lbl.seckill.util.RedisConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * @ClassName: WebSocketService
 * @Description: WebSocket消息推送服务
 * @Author: lbl
 * @Date: 2025/10/28
 */
@Service
@Slf4j
public class WebSocketService {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 推送抢答结果到指定密码的订阅者
     * @param seckillPassword 抢答密码
     * @param results 抢答结果列表
     */
    public void pushSeckillResult(Integer seckillPassword, List<SeckillResultVO> results) {
        String destination = "/topic/seckill/" + seckillPassword;
        log.info("推送抢答结果到WebSocket: destination={}, resultsCount={}", destination, results.size());
        messagingTemplate.convertAndSend(destination, results);
    }
    
    /**
     * 异步查询并推送抢答结果
     * 使用@Async避免阻塞抢答主流程，确保抢答性能
     * 
     * @param password 抢答密码
     */
    @Async("taskExecutor")
    public void asyncPushSeckillResults(int password) {
        try {
            Set<ZSetOperations.TypedTuple<String>> tuples =
                    stringRedisTemplate.opsForZSet().rangeWithScores(
                            RedisConstants.SECKILL_SUCCESS_KEY + password,
                            0, -1);
            
            List<SeckillResultVO> list = new ArrayList<>();
            if (tuples != null) {
                for (ZSetOperations.TypedTuple<String> t : tuples) {
                    SeckillResultVO vo = new SeckillResultVO();
                    vo.setDeviceId(t.getValue());
                    vo.setTimestamp(Instant.ofEpochMilli(t.getScore().longValue()).toString());
                    list.add(vo);
                }
            }
            
            pushSeckillResult(password, list);
        } catch (Exception e) {
            log.error("异步推送WebSocket消息失败, password={}: {}", password, e.getMessage(), e);
        }
    }
    
}

