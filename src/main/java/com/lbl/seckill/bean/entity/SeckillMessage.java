package com.lbl.seckill.bean.entity;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.datatype.jsr310.deser.InstantDeserializer;
import lombok.Data;

import java.time.Instant;

/**
 * @ClassName: Message
 * @Description:
 * @Author: lbl
 * @Date: 2025/10/27 09:29
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@Data
public class SeckillMessage {

    private int deviceId;

    private int seckillPassword;

    private Instant timestamp;
}
