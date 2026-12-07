package com.example.heritage.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 开启定时任务。
 *
 * <p>只用于订单超时回收。单机内存调度足够（本项目只有一个实例），
 * 多实例部署时同一个订单可能被两个实例同时扫到——但取消逻辑里有行锁与状态判断，
 * 第二次会直接跳过，不会重复回补库存。</p>
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
