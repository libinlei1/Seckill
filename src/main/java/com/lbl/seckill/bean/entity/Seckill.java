package com.lbl.seckill.bean.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

/**
 * @ClassName: SeckillDto
 * @Description:
 * @Author: lbl
 * @Date: 2025/10/27 09:41
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@Data
public class Seckill {

    @TableId(type = IdType.AUTO)
    private int seckillId;

    private int seckillPassword;

    private int amount;

    private String seckillResult;
}
