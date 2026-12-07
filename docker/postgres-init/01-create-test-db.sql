-- 容器首次初始化时执行，只跑一次（数据卷已存在则跳过）。
-- 目的：给集成测试一个独立库，避免测试数据污染开发库。

create database ich_platform_test owner ich;
