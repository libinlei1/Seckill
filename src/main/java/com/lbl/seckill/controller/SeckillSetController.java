package com.lbl.seckill.controller;

import com.lbl.seckill.bean.entity.Seckill;
import com.lbl.seckill.bean.entity.Result;
import com.lbl.seckill.service.SeckillSetService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * @ClassName: SeckillSetController
 * @Description: 抢答设置控制器
 * @Author: lbl
 * @Date: 2025/10/27 09:37
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@RestController
@Slf4j
public class SeckillSetController {

    @Autowired
    private SeckillSetService seckillSetService;

    @PostMapping("seckill/set")
    public Result setSeckill(@RequestBody Seckill seckill,@RequestParam int randomSeconds) {
        try {
            // 参数验证
            if (seckill == null) {
                log.error("抢答设置参数为空");
                return Result.error("抢答设置参数不能为空");
            }

            if (randomSeconds <= 0) {
                throw new IllegalArgumentException("随机秒数必须 > 0");
            }
            
            if (seckill.getSeckillPassword() <= 0) {
                log.error("抢答密码无效: {}", seckill.getSeckillPassword());
                return Result.error("抢答密码必须大于0");
            }
            
            if (seckill.getAmount() <= 0) {
                log.error("抢答数量无效: {}", seckill.getAmount());
                return Result.error("抢答数量必须大于0");
            }
            
            log.info("设置抢答活动，seckillPassword:{}, amount:{}", 
                seckill.getSeckillPassword(), seckill.getAmount());
            
            return seckillSetService.setSeckill(seckill,randomSeconds);
        } catch (Exception e) {
            log.error("设置抢答活动异常: {}", e.getMessage(), e);
            return Result.error("设置失败: " + e.getMessage());
        }
    }
}
