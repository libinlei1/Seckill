package com.lbl.seckill.service;

import com.lbl.seckill.bean.entity.Result;

public interface SeckillService {

    public void seckill(String msg) throws Exception;

    Result getResult(String seckillPassword);
}
