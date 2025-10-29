package com.lbl.seckill.mapper;

import com.lbl.seckill.bean.entity.Seckill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Set;

@Mapper
public interface SeckillMapper {
    Seckill getResult(String seckillPassword);

    void setResult(@Param("seckillPassword") String seckillPassword, @Param("ranged") String ranged);
}
