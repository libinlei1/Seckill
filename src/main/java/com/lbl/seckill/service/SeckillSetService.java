package com.lbl.seckill.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lbl.seckill.bean.entity.Seckill;
import com.lbl.seckill.bean.entity.Result;

public interface SeckillSetService extends IService<Seckill> {
    Result setSeckill(Seckill seckill,int randomSeconds);

}
