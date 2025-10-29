package com.lbl.seckill.controller;

import com.lbl.seckill.bean.entity.Result;
import com.lbl.seckill.service.SeckillService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * @ClassName: SeckillController 
 * @Description: 抢答控制器
 * @Author: lbl
 * @Date: 2025/10/27 14:32
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@RestController
@Slf4j
public class SeckillController {

    @Autowired
    private SeckillService seckillService;

    @RequestMapping("/seckill/getResult")
    public Result getResult(@RequestParam String seckillPassword) {
        try {
            // 参数验证
            if (seckillPassword == null || seckillPassword.trim().isEmpty()) {
                log.error("抢答密码为空");
                return Result.error("抢答密码不能为空");
            }
            
            // 验证密码格式
            try {
                int password = Integer.parseInt(seckillPassword);
                if (password <= 0) {
                    return Result.error("抢答密码必须大于0");
                }
            } catch (NumberFormatException e) {
                log.error("抢答密码格式错误: {}", seckillPassword);
                return Result.error("抢答密码格式错误");
            }
            
            log.info("查询抢答结果，seckillPassword: {}", seckillPassword);
            return seckillService.getResult(seckillPassword);
        } catch (Exception e) {
            log.error("查询抢答结果异常: {}", e.getMessage(), e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }
}
