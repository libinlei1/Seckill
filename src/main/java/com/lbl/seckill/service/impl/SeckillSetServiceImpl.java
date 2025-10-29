package com.lbl.seckill.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lbl.seckill.bean.entity.Seckill;
import com.lbl.seckill.bean.entity.Result;
import com.lbl.seckill.mapper.SeckillSetMapper;
import com.lbl.seckill.service.SeckillSetService;
import com.lbl.seckill.util.MqttSender;
import com.lbl.seckill.util.RedisConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * @ClassName: SeckillSetServiceImpl
 * @Description: 抢答设置服务实现
 * @Author: lbl
 * @Date: 2025/10/27 09:49
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@Service
@Slf4j
public class SeckillSetServiceImpl extends ServiceImpl<SeckillSetMapper, Seckill> implements SeckillSetService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private MqttSender mqttSender;

    @Autowired
    private ThreadPoolTaskScheduler taskScheduler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result setSeckill(Seckill seckill,int randomSeconds) {
        try {
            // 检查密码是否已存在（防止覆盖）
            String checkKey = RedisConstants.SECKILL_START_KEY + seckill.getSeckillPassword();
            Boolean exists = stringRedisTemplate.hasKey(checkKey);
            if (Boolean.TRUE.equals(exists)) {
                log.error("抢答活动密码已存在且正在进行中，seckillPassword: {}", seckill.getSeckillPassword());
                return Result.error("抢答密码已被使用，请更换密码");
            }
            
            // 先保存到数据库（如果密码重复，数据库唯一索引会抛出异常）
            boolean saveResult = save(seckill);
            if (!saveResult) {
                log.error("保存抢答活动到数据库失败");
                return Result.error("保存抢答活动失败");
            }

            // 再设置Redis缓存名额
            String stockKey = RedisConstants.SECKILL_AMOUNT_KEY + seckill.getSeckillPassword();
            stringRedisTemplate.opsForValue().set(stockKey, String.valueOf(seckill.getAmount()));

            // 清除可能存在的旧结果（包括ZSet和Hash）
            String successKey = RedisConstants.SECKILL_SUCCESS_KEY + seckill.getSeckillPassword();
            String timestampKey = "seckill:timestamp:" + seckill.getSeckillPassword();
            stringRedisTemplate.delete(successKey);
            stringRedisTemplate.delete(timestampKey);

            // 延迟执行（只跑一次）
            taskScheduler.schedule(() -> {
                stringRedisTemplate.opsForValue()
                        .set(RedisConstants.SECKILL_START_KEY + seckill.getSeckillPassword(), "",1, TimeUnit.HOURS);
                mqttSender.send("seckill/admin", "start");
            }, Instant.now().plusSeconds(randomSeconds));

            log.info("抢答活动设置成功，seckillId:{}, seckillPassword:{}, amount:{}",
                    seckill.getSeckillId(), seckill.getSeckillPassword(), seckill.getAmount());

            return Result.success();
        } catch (Exception e) {
            log.error("设置抢答活动异常: {}", e.getMessage(), e);
            throw e;
        }
    }

}
