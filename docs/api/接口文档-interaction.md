# 接口文档 · 互动（interaction）

> 本文档由后端在模块完成时产出，示例响应均为真实运行结果（本地 PG16 + 本服务实跑抓取）。
> 对应测试集：`server-api/http/07-interaction.http`（50 步，可从上往下直接跑）
> 前端按本文档开发，字段以"响应示例"为准；文档与代码不一致时以文档为准并提 issue。

## 1. 模块职责

负责四件事：**收藏**（项目 / 传承人 / 作品 / 资讯 / 活动 / 商品）、**关注传承人**、**一级评论**、**浏览记录**。

边界：

- 不负责对象本身的增删改查与上下架 —— 那是 heritage / work / content / product 的事，本模块只保存"谁对什么做了动作"，并在写入时校验对象当前是否公开可见；
- 不负责内容审核 —— 评论只有一个"是否违规"的开关，由管理员判定，不做自动审核、不做敏感词库；
- **商品只能收藏、不能评论**。商城已经去掉了"评价"，开放商品评论等于把它绕回来，还要连带做"只有买过才能评"的校验；
- 不做二级回复：表和字段留了 `parentId` / `rootId`，业务层强制为空，入参里也没有这两个字段。

## 2. 接口清单

| 方法 | 路径 | 权限 | 说明 | 对应页面 |
|------|------|------|------|----------|
| GET | `/public/comments` | 公开 | 某对象的评论列表，只返回未违规 | 项目/作品/资讯/活动详情页评论区 |
| GET | `/public/comments/count` | 公开 | 批量评论数（违规不计） | 任意列表页角标 |
| GET | `/public/favorites/count` | 公开 | 批量收藏数 | 任意列表页角标、详情页 |
| GET | `/public/follows/count` | 公开 | 批量粉丝数 | 传承人列表 |
| GET | `/public/follows/fans` | 公开 | 单个传承人粉丝数 | 传承人主页头部 |
| POST | `/api/favorites` | 登录 | 收藏 | 详情页收藏按钮 |
| POST | `/api/favorites/{id}/delete` | 登录 | 取消收藏 | 详情页 / 我的收藏 |
| GET | `/api/favorites` | 登录 | 我的收藏分页 | 我的收藏 |
| GET | `/api/favorites/state` | 登录 | 某对象是否已收藏 | 详情页按钮初始态 |
| POST | `/api/follows` | 登录 | 关注传承人 | 传承人主页关注按钮 |
| POST | `/api/follows/{id}/delete` | 登录 | 取消关注 | 传承人主页 / 我的关注 |
| GET | `/api/follows` | 登录 | 我的关注分页 | 我的关注 |
| GET | `/api/follows/state` | 登录 | 是否已关注 | 传承人主页按钮初始态 |
| POST | `/api/comments` | 登录 | 发表评论（一级） | 详情页评论框 |
| POST | `/api/comments/{id}/delete` | 登录 | 删除自己的评论 | 评论区自己的那条 |
| GET | `/api/comments/mine` | 登录 | 我的评论分页 | 个人中心 · 我的评论 |
| POST | `/api/browse-history` | 登录 | 记录一次浏览（幂等） | 详情页加载完成后调用 |
| GET | `/api/browse-history` | 登录 | 我的浏览记录分页 | 个人中心 · 浏览记录 |
| POST | `/api/browse-history/{id}/delete` | 登录 | 删除单条 | 浏览记录列表项 |
| POST | `/api/browse-history/clear` | 登录 | 清空浏览记录 | 浏览记录页"清空" |
| GET | `/admin/comments` | ADMIN | 评论分页（可筛违规） | 后台 · 评论管理 |
| POST | `/admin/comments/{id}/violation` | ADMIN | 标记 / 撤销违规 | 后台 · 评论管理 |
| POST | `/admin/comments/{id}/delete` | ADMIN | 管理员删除评论 | 后台 · 评论管理 |

> 路径前缀说明：本模块按 `.codex/开发规范/03-API与错误码.md` 用 `/api/**`（登录用户）。商城的 `/user/**` 是早期写法，属历史偏差，后续统一时单独提交，不与本模块混在一起。

## 3. 请求与响应示例

### 3.1 收藏（POST /api/favorites）

```http
POST {{baseUrl}}/api/favorites
Authorization: Bearer {{userToken}}
Content-Type: application/json

{ "businessType": "ARTICLE", "businessId": 8 }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 6,
    "businessType": "ARTICLE",
    "businessTypeLabel": "资讯",
    "businessId": 8,
    "title": "文档示例资讯",
    "available": true,
    "createdAt": "2026-12-07T19:33:33+08:00"
  },
  "traceId": "b8b070e3beaa"
}
```

重复收藏（失败示例）：

```json
{ "code": 40905, "message": "已收藏，请勿重复操作", "traceId": "7f8b8ede48d9" }
```

### 3.2 我的收藏（GET /api/favorites）

```http
GET {{baseUrl}}/api/favorites?businessType=ARTICLE&page=1&size=2
Authorization: Bearer {{userToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 6,
        "businessType": "ARTICLE",
        "businessTypeLabel": "资讯",
        "businessId": 8,
        "title": "文档示例资讯",
        "available": true,
        "createdAt": "2026-12-07T19:33:33+08:00"
      },
      {
        "id": 3,
        "businessType": "ARTICLE",
        "businessTypeLabel": "资讯",
        "businessId": 1,
        "title": "苏绣入选国家级非遗代表性项目名录",
        "cover": "/files/demo/article-suxiu.jpg",
        "available": true,
        "createdAt": "2026-12-07T19:32:23+08:00"
      }
    ],
    "total": 2,
    "page": 1,
    "size": 2
  },
  "traceId": "ecef84409f51"
}
```

### 3.3 收藏状态（GET /api/favorites/state）

```http
GET {{baseUrl}}/api/favorites/state?businessType=ARTICLE&businessId=8
Authorization: Bearer {{userToken}}
```

```json
{ "code": 0, "message": "ok", "data": { "id": 3, "active": true }, "traceId": "34dad4f88951" }
```

未收藏时：`{"data":{"id":null,"active":false}}`。

取消收藏时清理不存在的记录（失败示例）：

```json
{ "code": 40401, "message": "收藏记录不存在", "traceId": "40dd8dddbe15" }
```

### 3.4 批量收藏数（GET /public/favorites/count）

```http
GET {{baseUrl}}/public/favorites/count?businessType=ARTICLE&businessIds=8
```

```json
{ "code": 0, "message": "ok", "data": { "8": 1 }, "traceId": "c5cc45d8cbdd" }
```

> 返回的是对象：键是"对象 ID 的字符串形式"，值是数量。没有收藏的对象**不会**出现在返回里，前端用 `data[id] ?? 0`。

### 3.5 关注传承人（POST /api/follows）

```http
POST {{baseUrl}}/api/follows
Authorization: Bearer {{userToken}}
Content-Type: application/json

{ "inheritorId": 1 }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 4,
    "inheritorId": 1,
    "realName": "陈守拙",
    "styleSchool": "苏绣·平针",
    "available": true,
    "createdAt": "2026-12-07T19:33:33+08:00"
  },
  "traceId": "2b8369dd17b9"
}
```

（上面的 traceId 是重复关注时的失败响应：`40905 已关注，请勿重复操作`。）

关注自己：

```json
{ "code": 40001, "message": "不能关注自己", "traceId": "..." }
```

### 3.6 我的关注（GET /api/follows）与粉丝数

```http
GET {{baseUrl}}/api/follows?page=1&size=2
Authorization: Bearer {{userToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 3,
        "inheritorId": 1,
        "realName": "陈守拙",
        "styleSchool": "苏绣·平针",
        "available": true,
        "createdAt": "2026-12-07T19:33:10+08:00"
      }
    ],
    "total": 1,
    "page": 1,
    "size": 2
  },
  "traceId": "ded0bb9a8d35"
}
```

```http
GET {{baseUrl}}/public/follows/fans?inheritorId=1
```

```json
{ "code": 0, "message": "ok", "data": 1, "traceId": "c680f449ae6c" }
```

### 3.7 发表评论（POST /api/comments）

```http
POST {{baseUrl}}/api/comments
Authorization: Bearer {{userToken}}
Content-Type: application/json

{ "businessType": "ARTICLE", "businessId": 8, "content": "文档示例评论：针法讲解很清楚。" }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 6,
    "businessType": "ARTICLE",
    "businessTypeLabel": "资讯",
    "businessId": 8,
    "businessTitle": "文档示例资讯",
    "accountId": 3,
    "accountName": "演示用户",
    "content": "文档示例评论：针法讲解很清楚。",
    "violation": false,
    "mine": true,
    "createdAt": "2026-12-07T19:33:33+08:00"
  },
  "traceId": "d750908a2810"
}
```

失败示例：

```json
{ "code": 40001, "message": "商品不支持评论", "traceId": "..." }
{ "code": 40001, "message": "评论内容不能为空", "traceId": "..." }
{ "code": 40401, "message": "作品不存在或已下架", "traceId": "..." }
```

### 3.8 评论列表（GET /public/comments）

```http
GET {{baseUrl}}/public/comments?businessType=ARTICLE&businessId=8&size=2
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 6,
        "businessType": "ARTICLE",
        "businessTypeLabel": "资讯",
        "businessId": 8,
        "businessTitle": "文档示例资讯",
        "accountId": 3,
        "accountName": "演示用户",
        "content": "文档示例评论：针法讲解很清楚。",
        "violation": false,
        "mine": false,
        "createdAt": "2026-12-07T19:33:33+08:00"
      }
    ],
    "total": 1,
    "page": 1,
    "size": 2
  },
  "traceId": "822e8044aa91"
}
```

> 同一个接口，带 token 访问时 `mine` 会按登录者计算；不带 token 时恒为 `false`。

### 3.9 我的评论（GET /api/comments/mine）

结构同上，区别只有两点：包含**自己已被判违规**的评论（`violation=true` + `violationReason`），并且每条都带 `businessTitle`。

### 3.10 浏览记录（POST /api/browse-history）

```http
POST {{baseUrl}}/api/browse-history?businessType=ARTICLE&businessId=8
Authorization: Bearer {{userToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 6,
    "businessType": "ARTICLE",
    "businessTypeLabel": "资讯",
    "businessId": 8,
    "title": "文档示例资讯",
    "available": true,
    "createdAt": "2026-12-07T19:33:33+08:00",
    "viewedAt": "2026-12-07T19:33:33+08:00"
  },
  "traceId": "abdda1b9ad6d"
}
```

> 参数走 query string，不是 JSON body。重复调用返回同一个 `id`，`createdAt` 不变，`viewedAt` 刷新。

### 3.11 我的浏览记录 / 清空（GET、POST）

```http
GET {{baseUrl}}/api/browse-history?page=1&size=2
Authorization: Bearer {{userToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 6,
        "businessType": "ARTICLE",
        "businessTypeLabel": "资讯",
        "businessId": 8,
        "title": "文档示例资讯",
        "available": true,
        "createdAt": "2026-12-07T19:33:33+08:00",
        "viewedAt": "2026-12-07T19:33:33+08:00"
      }
    ],
    "total": 1,
    "page": 1,
    "size": 2
  },
  "traceId": "27e005ebf0c2"
}
```

```http
POST {{baseUrl}}/api/browse-history/clear
Authorization: Bearer {{userToken}}
```

```json
{ "code": 0, "message": "ok", "data": 12, "traceId": "..." }
```

> `data` 是实际删除条数，可直接用于"已清空 N 条"的提示。

### 3.12 后台评论列表与违规判定（GET /admin/comments、POST /admin/comments/{id}/violation）

```http
GET {{baseUrl}}/admin/comments?violation=true&size=1
Authorization: Bearer {{adminToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 3,
        "businessType": "PROJECT",
        "businessTypeLabel": "非遗项目",
        "businessId": 1,
        "businessTitle": "苏绣",
        "accountId": 7,
        "accountName": "inheritor03",
        "content": "想学刺绣的加我微信，一对一教学，价格便宜。",
        "violation": true,
        "violationReason": "演示数据：评论含站外联系方式",
        "mine": false,
        "createdAt": "2026-12-07T16:32:23+08:00"
      }
    ],
    "total": 1,
    "page": 1,
    "size": 1
  },
  "traceId": "46dfcd59bed8"
}
```

```http
POST {{baseUrl}}/admin/comments/3/violation
Authorization: Bearer {{adminToken}}
Content-Type: application/json

{ "violation": true, "reason": "评论含站外联系方式" }
```

成功时返回更新后的评论（结构同上），失败示例：

```json
{ "code": 40001, "message": "标记违规时请填写判定说明", "traceId": "..." }
```

撤销：

```http
POST {{baseUrl}}/admin/comments/3/violation
Authorization: Bearer {{adminToken}}
Content-Type: application/json

{ "violation": false }
```

## 4. 错误码

| code | HTTP | 触发条件 | 前端处理建议 |
|------|------|----------|--------------|
| 40001 | 400 | 参数校验失败；评论内容空白；标记违规未填说明；批量 ID 超过 100 | 展示 `message`，评论框保留原文 |
| 40002 | 400 | 请求体不是合法 JSON（如 `businessId` 传了空） | 检查入参序列化 |
| 40101 | 401 | 未登录访问 `/api/**` | 跳登录页，登录后回到当前页 |
| 40301 | 403 | 非管理员访问 `/admin/comments` | 提示无权限 |
| 40302 | 403 | 取消他人收藏/关注、删除他人评论 | 提示 `message` |
| 40401 | 404 | 收藏/关注/评论/浏览的目标不存在或已下架；记录 ID 不存在 | 详情页提示"内容已下架"，列表页刷新 |
| 40905 | 409 | 重复收藏、重复关注 | 把按钮直接改成"已收藏/已关注"，不要弹错 |

## 5. 状态与规则

### 收藏

- 唯一性：同一账号对同一 `(businessType, businessId)` 只能收藏一次，重复返回 40905；
- 取消收藏按**收藏记录 ID**，不按对象 ID —— 记录 ID 由 `/state` 或列表拿到；
- 目标下架后收藏记录保留：列表里 `available=false`、`title`/`cover` 为 `null`，前端显示"内容已下架"，用户可自行取消；
- 商品可以收藏（心愿单），不能评论。

### 关注

- 关注对象是**传承人档案 ID**（`inheritorProfile.id`），不是账号 ID；
- 传承人未通过审核 → 404；不能关注自己 → 40001；重复 → 40905；
- 传承人档案被删除时，关注关系由外键级联删除，粉丝数不会指向空档案。

### 评论

- 只做一级：入参没有 `parentId`，服务端写入恒为 `null`；
- 可评论类型：项目、传承人、作品、资讯、活动；**商品不支持**（40001）；
- 内容：去掉首尾空白后 1–500 字，全空白按 40001 拒绝；
- 违规：管理员标记后 `violation=true`，**前台列表整条过滤**，作者在"我的评论"和后台仍能看到，`violationReason` 给出原因；撤销后立即恢复；
- 删除：作者可删自己的（`40302` 拦别人的），管理员可删任意；都是硬删除。

### 浏览记录

- 幂等：同一账号对同一对象只有一条，`viewedAt` 即最近浏览时间；
- 写入时校验目标公开可见，不可见返回 404，避免历史里堆出一堆"已下架"；
- 排序：按最近浏览倒序；可按 `businessType` 筛选；
- 上限：不做按条数淘汰（记录数上限由"对象总数"天然约束），提供单条删除与全部清空。

### 归属与权限

- 只能操作自己的收藏、关注、评论、浏览记录；越权统一 `403 / 40302`；
- 所有 `/api/**` 接口从登录态取账号，路径与入参里都不出现 `accountId`，不存在"传别人 ID"的入口；
- `/public/**` 只读，未登录可访问。

### 边界值

| 项 | 规则 |
|----|------|
| 分页 | `size` 默认 10、上限 100（超出自动截断） |
| 批量计数 | 一次最多 100 个对象，超出 40001 |
| 评论长度 | 1–500 字（去空白后） |
| 违规说明 | ≤ 200 字，标记违规时必填 |
| 收藏/关注说明 | 无备注字段，保持轻量 |

## 6. 前端实现建议

### 需要缓存的字典

- `businessTypeLabel` 已由后端下发，前端不要自己维护中文映射；
- 收藏状态与关注状态**不要全局缓存**：详情页进入时用 `/state` 现查，避免两个页面看到不同状态。

### 列表与搜索

- 我的收藏 / 关注 / 评论 / 浏览记录都用页码分页（`page` 从 1 开始），默认 `size=10`；
- 我的收藏支持按 `businessType` 筛选，建议做成分段控件（全部 / 项目 / 作品 / 资讯 / 活动 / 商品）；
- 浏览记录按"最近浏览"倒序，不要二次排序。

### 字段处理

- 后端已格式化、前端直接显示：`businessTypeLabel`、`createdAt` / `viewedAt`（已带 `+08:00`）；
- 前端需要自己算：相对时间（"3 分钟前"）由前端按 `createdAt` 换算；
- `available=false` 时 `title`/`cover` 为 `null`，不要拿它去拼 `src`。

### 交互分支

- 详情页加载顺序：拉详情 → 若已登录，并行拉 `/state`、评论列表、收藏数、评论数；
- 收藏/关注按钮：先按 `/state` 渲染，点击后按返回的 `id` 记住记录，二次点击直接用该 `id` 调删除；
- 两个按钮都要**防重复点击**：连点会撞上 40905，虽然无害但会弹错；
- 评论发表成功后把返回的对象**直接插入列表头部**，不要整页重刷；
- 违规判定只在后台出现：前台不需要"显示违规评论"的开关。

### 空态 / 加载态 / 错误态

- 空态文案：我的收藏"还没有收藏，去逛逛非遗项目"；我的关注"还没有关注的传承人"；浏览记录"最近没有浏览任何内容"；
- 评论区空态："还没有评论，来说两句"；
- 评论提交中禁用按钮并显示"发表中"；清空浏览记录前二次确认；
- 列表接口 401 时跳登录，403 时不跳转只提示。
