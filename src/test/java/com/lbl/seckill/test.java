package com.lbl.seckill;

import java.time.Instant;
import java.time.ZoneId;

/**
 * @ClassName: test
 * @Description:
 * @Author: lbl
 * @Date: 2025/10/28 11:01
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
public class test {

    public static void main(String[] args) {
        Instant now = Instant.now();
        // 转成北京时间
        String bj = now.atZone(ZoneId.of("Asia/Shanghai"))
                .toLocalDateTime()
                .toString();          // 2025-10-28T13:21:35.203
        System.out.println("北京时间：" + bj);
    }
}
