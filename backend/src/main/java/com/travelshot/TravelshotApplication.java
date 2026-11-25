package com.travelshot;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 旅拍预约与修片交付管理系统启动类。
 *
 * 业务流程：客户选套餐 → 定金锁档期 → 摄影师拍摄上传原片 → 客户在线选片
 * → 店长审核加选并派单 → 修图师修片 → 客户确认 → 交付高清成片（返工最多 2 次免费）。
 */
@SpringBootApplication
@EnableTransactionManagement
@MapperScan("com.travelshot.mapper")
public class TravelshotApplication {

    public static void main(String[] args) {
        SpringApplication.run(TravelshotApplication.class, args);
    }
}
