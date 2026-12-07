# AGENTS.md

## 项目

非遗系统（课程 T013 的优化复现）。**后端由 AI 实现，用户只做审核**；前端由组员用 Gemini 实现，单应用多角色。

## 开工前必读（按顺序）

1. 本文件
2. `.codex/开发规范/00-索引.md`
3. `计划与方案/非遗系统-优化复现-技术方案.md` 的 §1、§5、§6、§7

## 技术栈（不得擅自更换）

Java 17 · Spring Boot 3.3.x · Spring Data JPA · PostgreSQL 16 + pgvector · Flyway · Spring Security 6 + JWT · springdoc-openapi · Testcontainers · Docker Compose

前端 Vue 3 + Element Plus + ECharts 由 Gemini 负责，不在本仓库改动。

## 硬约束

### 结构

- 包结构按业务竖切：`<module>.{controller,service,repository,entity,dto,vo}`；公共能力放 `common` / `config` / `security` / `infra`
- 依赖方向：controller → service → repository，禁止反向调用与跨层调用
- Controller ≤ 5 行，只做收参、`@Valid`、调 Service、包 `Result`
- Repository 不写业务判断；Service 不向外返回 Entity

### 持久化

- 主键 `bigserial`（`GenerationType.IDENTITY`）；表名单数 snake_case
- 时间统一 `Instant`，出参东八区 `+08:00`；金额 `BigDecimal` + `numeric(10,2)`
- 枚举 `@Enumerated(STRING)`，迁移脚本加 check 约束
- 硬删除；账号不删，只改 `status`
- 关联默认 `LAZY`，禁止 `EAGER`；禁止在循环里查关联
- 迁移用 Flyway，`ddl-auto=validate`，禁止手工改表

### 查询与事务

- 动态条件用 Specification、固定查询用 JPQL、统计与向量检索用 native
- 分页统一 `PageResult`，`size ≤ 100`
- 事务只在 Service：写 `@Transactional`，读 `@Transactional(readOnly = true)`

### API

- 只用 GET / POST；删除 `POST /{id}/delete`，批量保存 `POST /.../save`
- 统一 `Result<T>`；HTTP 状态码真实（400/401/403/404/409/429/500）
- 错误码 5 位分段，见 `03-API与错误码.md`
- DTO 用 record + Jakarta Validation，中文 message；Entity 不外返
- 接口变更必须先改 OpenAPI 并通知前端

### 质量

- 关键路径测试：鉴权、库存、师承环、订单超时；每模块 1 条冒烟
- 日志 SLF4J + traceId；禁止打印密码、token、证件号、完整手机号
- 注释用中文 Javadoc，说明"为什么"；DTO 字段必须注释
- 新增依赖需先提案，不得擅自引入

## 上下文恢复协议

每次新会话、或上下文明显变长后：

1. 读本文件 → `00-索引.md` → 技术方案对应章节；
2. 读当前模块代码与最近一次交付记录（`.codex/交付记录/`）；
3. 回复开头声明：本次做哪个模块、将遵守哪几条规范；
4. 完成后写交付记录，更新索引里的"当前进度"。

## 交付协议

按模块交付，每次附：变更清单、接口变更、测试结果、规范自检表。**用户审核通过后再进入下一模块**，不连续交付多个模块。
