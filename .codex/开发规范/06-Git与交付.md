# 06 · Git 与交付

## 1. 仓库与分支

- 主分支 `main`，保持可运行；
- 功能分支 `feat/<module>`，如 `feat/mall-order`；
- 一个模块一个分支，合并前跑 `./mvnw verify`；
- 不直接向 `main` 推代码。

## 2. 提交规范

Conventional Commits，scope 用模块名：

```
feat(heritage): 新增项目分页与详情接口
fix(mall): 修复并发下单库存超卖
refactor(account): 抽取账号资料模板
test(lineage): 补充师承环检测用例
docs(spec): 补充错误码 40904
chore(deps): 引入 hypersistence-utils
```

- 标题 ≤ 50 字，中文，动词开头；
- 正文说明"为什么"，不写"改了哪些文件"；
- 一个提交只做一件事，不混格式化与业务；
- 迁移脚本与对应实体改动放在同一个提交。

## 3. 交付单元

按模块交付，一个模块包含：

```
1. 变更清单      新增/修改的类、表、接口
2. 接口文档      docs/api/接口文档-<module>.md（六节齐全）
3. 测试集        server-api/http/<序号>-<module>.http（可不改参数连跑通过）
4. 数据库变更    迁移文件名、影响表、是否需要回填
5. 测试结果      ./mvnw verify 摘要 + 新增用例列表 + 接口变更计数
6. 规范自检表    见 §4
7. 已知风险      未覆盖场景、待确认事项
```

写入 `.codex/交付记录/YYYY-MM-DD-<模块>.md`，并在 `00-索引.md` 的"当前进度"更新状态。

**接口文档写在代码同批提交里**，不要代码先合并、文档后补。交付记录里必须有一行接口变更计数：`新增 N / 修改 M / 删除 K`，有 `BREAKING` 单独标出并说明前端受影响页面。

## 4. 规范自检表（每次交付必填）

| 检查项 | 通过 |
|--------|------|
| Controller ≤ 5 行，无业务判断 | ☐ |
| Service 未返回 Entity，未注入他人 Repository | ☐ |
| DTO/VO 为 record，转换用静态工厂 | ☐ |
| 实体无 `@Data`、无 `EAGER`、无 `@ManyToMany` | ☐ |
| 主键 IDENTITY、时间 Instant、枚举 STRING | ☐ |
| 金额 BigDecimal + numeric(10,2) | ☐ |
| 列表接口无循环查库（SQL 条数已确认） | ☐ |
| 分页 size 上限 100 | ☐ |
| 事务只在 Service，读方法 readOnly | ☐ |
| 迁移脚本新增而非修改，`ddl-auto=validate` 通过 | ☐ |
| 统一 Result，HTTP 状态码真实 | ☐ |
| 写接口有归属校验（传承人/用户资源） | ☐ |
| 关键动作有日志，无敏感信息 | ☐ |
| 新增核心逻辑有测试，`./mvnw verify` 通过 | ☐ |
| 接口文档六节齐全，示例响应为真实运行结果 | ☐ |
| `.http` 测试集不需改参数即可连跑通过 | ☐ |
| `openapi.yaml` 已重新导出且与代码一致 | ☐ |

任一项不通过，不提交审核。

## 5. 审核方（用户）检查清单

不需要看全部代码，重点看五处：

1. **接口文档**：`docs/api/接口文档-<module>.md` 的六节是否齐全，示例响应与 `.http` 实跑结果是否一致；
2. **权限**：这个接口普通用户/传承人能不能越权调到；
3. **状态流转**：审核、订单、报名是否有非法跃迁；
4. **钱与库存**：金额是否后端算、库存是否可能为负；
5. **迁移**：是否只新增、不改历史脚本。

## 6. 回滚

- 代码：`git revert <commit>`，不 `reset --hard` 已推送的分支；
- 数据库：迁移不做回滚脚本，出问题写新的修复迁移；
- 配置：环境变量变更需在交付说明里单独标注，便于回退。

## 7. 交付记录模板

```md
# 2026-12-08 · 账号与档案

## 变更
- 新增 AccountService / AuthController
- 新增迁移 V3__account_token.sql

## 接口
- 新增 8 / 修改 0 / 删除 0，无 BREAKING
- 文档：docs/api/接口文档-auth.md
- 测试集：server-api/http/01-auth.http

## 测试
- ./mvnw verify：42 passed
- 新增 AuthApiTest 4 条

## 自检
（粘贴 §4 表格，全部勾选）

## 风险
- 邮件找回密码暂未接入，使用固定验证码占位
```
