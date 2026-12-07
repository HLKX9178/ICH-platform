# 接口文档 · 资讯与活动（content）

> 本文档由后端在模块完成时产出，示例响应均为真实运行结果（`traceId` 每次不同属正常）。
> 对应测试集：`server-api/http/06-content.http`
> 前端按本文档开发，字段以"响应示例"为准。

## 1. 模块职责

负责**资讯发布**与**活动报名**两件事，它们共用"内容 + 时间窗"的形态，但治理方式不同：

| | 资讯 | 活动 |
|--|------|------|
| 谁维护 | 运营 / 管理员自己写 | 传承人提交，管理员审核 |
| 状态 | `DRAFT` / `PUBLISHED` / `OFFLINE` | `PENDING` / `PASSED` / `REJECTED` |
| 前台可见条件 | 已发布 | 审核通过 |
| 时间语义 | 无 | 活动时间窗 + 报名时间窗，二者都要校验 |

边界：

- 不管非遗项目与传承人资料（见 `heritage`、`lineage-work` 文档）
- 不管商城交易（见 `mall` 文档）
- **不做支付**：活动费用只是展示字段，报名不涉及扣款（线下收取）

## 2. 接口清单

共 19 条路径、23 个接口。

| 方法 | 路径 | 权限 | 说明 | 对应页面 |
|------|------|------|------|----------|
| GET | `/public/articles` | 公开 | 资讯分页（关键字、项目） | 资讯列表页、首页资讯区 |
| GET | `/public/articles/{id}` | 公开 | 资讯详情，浏览量自增 | 资讯详情页 |
| GET | `/public/activities` | 公开 | 活动分页（关键字、项目、传承人、阶段） | 活动列表页、项目详情 · 活动区 |
| GET | `/public/activities/{id}` | 公开（可带 token） | 活动详情，登录时附 `mySignup` | 活动详情页 |
| GET | `/admin/articles` | ADMIN | 资讯列表（含草稿/下架） | 后台 · 资讯管理 |
| GET | `/admin/articles/{id}` | ADMIN | 资讯详情 | 后台 · 资讯编辑 |
| POST | `/admin/articles` | ADMIN | 新增资讯（草稿） | 后台 · 新增资讯 |
| POST | `/admin/articles/{id}` | ADMIN | 修改资讯 | 后台 · 资讯编辑 |
| POST | `/admin/articles/{id}/status` | ADMIN | 发布 / 下架 | 后台 · 资讯列表开关 |
| POST | `/admin/articles/{id}/delete` | ADMIN | 删除资讯 | 后台 · 资讯列表 |
| GET | `/inheritor/activities` | INHERITOR | 我的活动（含待审/驳回） | 工作台 · 活动管理 |
| GET | `/inheritor/activities/{id}` | INHERITOR | 我的活动详情 | 工作台 · 活动编辑 |
| POST | `/inheritor/activities` | INHERITOR | 发布活动（待审核） | 工作台 · 发布活动 |
| POST | `/inheritor/activities/{id}` | INHERITOR | 修改活动（已通过则退回待审） | 工作台 · 活动编辑 |
| POST | `/inheritor/activities/{id}/delete` | INHERITOR | 删除活动（有人报名则拒绝） | 工作台 · 活动管理 |
| GET | `/inheritor/activities/{id}/signups` | INHERITOR | 报名名单 | 工作台 · 报名名单 |
| POST | `/inheritor/signups/{id}/checkin` | INHERITOR | 现场签到 | 工作台 · 签到核验 |
| POST | `/user/activities/{id}/signup` | 登录 | 报名活动 | 活动详情 · 立即报名 |
| GET | `/user/signups` | 登录 | 我的报名 | 个人中心 · 我的报名 |
| POST | `/user/signups/{id}/cancel` | 登录 | 取消报名 | 个人中心 · 我的报名 |
| GET | `/admin/activities` | ADMIN | 活动审核队列 | 后台 · 活动审核 |
| GET | `/admin/activities/{id}` | ADMIN | 活动详情（审核用） | 后台 · 审核详情 |
| POST | `/admin/activities/{id}/audit` | ADMIN | 通过 / 驳回 | 后台 · 审核操作 |

## 3. 请求与响应示例

### 3.1 资讯列表（公开）

```http
GET {{baseUrl}}/public/articles?size=5
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 1,
        "title": "苏绣入选国家级非遗代表性项目名录",
        "cover": "/files/demo/article-suxiu.jpg",
        "summary": "苏绣以\"平、齐、细、密、匀、顺、和、光\"八字著称，本次入选的是苏州刺绣研究所申报的传统美术类项目。",
        "author": "非遗编辑部",
        "source": "苏州市文化广电和旅游局",
        "projectId": 1,
        "projectName": "苏绣",
        "publishStatus": "PUBLISHED",
        "top": true,
        "sortOrder": 0,
        "viewCount": 0,
        "createdAt": "2026-12-07T19:08:38+08:00"
      },
      {
        "id": 2,
        "title": "昆曲进校园：六百年的水磨腔如何被年轻人接住",
        "cover": "/files/demo/article-kunqu.jpg",
        "summary": "一所中学把昆曲社团做成了必修选修课，三年下来，能完整唱下《游园惊梦》的学生有 37 人。",
        "author": "非遗编辑部",
        "source": "中国非物质文化遗产网",
        "projectId": 2,
        "projectName": "昆曲",
        "publishStatus": "PUBLISHED",
        "top": false,
        "sortOrder": 10,
        "viewCount": 0,
        "createdAt": "2026-12-07T19:08:38+08:00"
      }
    ],
    "total": 2,
    "page": 1,
    "size": 5
  },
  "traceId": "..."
}
```

排序固定为 **置顶 → `sortOrder` 升序 → 最新**，前端不需要再排。

### 3.2 资讯详情（浏览量自增）

```http
GET {{baseUrl}}/public/articles/1
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "title": "苏绣入选国家级非遗代表性项目名录",
    "cover": "/files/demo/article-suxiu.jpg",
    "summary": "苏绣以\"平、齐、细、密、匀、顺、和、光\"八字著称……",
    "content": "<p>苏绣发源于苏州吴县一带，至今已有两千余年历史。宋代已具相当规模，明清时期形成\"家家养蚕、户户刺绣\"的局面。</p><p>本次入选项目以传统针法体系为核心，涵盖平针、套针、乱针、打籽等 40 余种针法。</p>",
    "videoUrl": null,
    "author": "非遗编辑部",
    "source": "苏州市文化广电和旅游局",
    "projectId": 1,
    "projectName": "苏绣",
    "publishStatus": "PUBLISHED",
    "top": true,
    "sortOrder": 0,
    "viewCount": 2,
    "createdAt": "2026-12-07T19:08:38+08:00",
    "updatedAt": "2026-12-07T19:08:38+08:00"
  },
  "traceId": "..."
}
```

连续两次请求，`viewCount` 从 1 变 2 —— 自增由后端完成，前端不要自己 +1。

草稿或已下架：

```json
{ "code": 40401, "message": "资讯不存在或已下架", "traceId": "de0f9d4308ae" }
```

### 3.3 后台新增与发布

```http
POST {{baseUrl}}/admin/articles
Authorization: Bearer {{adminToken}}
Content-Type: application/json

{ "title": "评审通知", "summary": "测试集创建", "content": "<p>正文</p>", "author": "编辑部", "source": "本站" }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 4,
    "title": "评审通知190916",
    "summary": "测试集创建",
    "content": "<p>正文</p>",
    "author": "编辑部",
    "source": "本站",
    "publishStatus": "DRAFT",
    "top": false,
    "sortOrder": 0,
    "viewCount": 0,
    "createdAt": "2026-12-07T19:09:16+08:00",
    "updatedAt": "2026-12-07T19:09:16+08:00"
  },
  "traceId": "..."
}
```

发布：

```http
POST {{baseUrl}}/admin/articles/4/status
Authorization: Bearer {{adminToken}}
Content-Type: application/json

{ "publishStatus": "PUBLISHED" }
```

```json
{ "code": 0, "message": "ok", "traceId": "0720a3dfb189" }
```

没有正文就发布：

```json
{ "code": 40901, "message": "发布前请先填写正文", "traceId": "ad4d838f14c4" }
```

### 3.4 活动列表（公开）

```http
GET {{baseUrl}}/public/activities?size=5
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 1,
        "title": "苏绣双面绣体验课 · 平江路",
        "cover": "/files/demo/activity-suxiu.jpg",
        "summary": "两小时 hands-on：从劈线到落针，带走一件自己绣的团扇扇面。",
        "inheritorId": 1,
        "inheritorName": "陈守拙",
        "projectId": 1,
        "projectName": "苏绣",
        "locationName": "平江路非遗工坊",
        "startTime": "2026-12-17T19:08:38+08:00",
        "endTime": "2026-12-17T22:08:38+08:00",
        "signupStart": "2026-12-06T19:08:38+08:00",
        "signupEnd": "2026-12-14T19:08:38+08:00",
        "capacity": 20,
        "signupCount": 1,
        "remaining": 19,
        "fee": 128.00,
        "auditStatus": "PASSED",
        "state": "UPCOMING",
        "stateLabel": "即将开始",
        "signupOpen": true
      }
    ],
    "total": 3,
    "page": 1,
    "size": 5
  },
  "traceId": "..."
}
```

查询参数：

| 参数 | 说明 |
|------|------|
| `keyword` | 匹配标题与简介，**需 URL 编码** |
| `projectId` / `inheritorId` | 按项目或主办人筛选 |
| `state` | `UPCOMING` / `ONGOING` / `ENDED`；**不传则默认排除已结束** |

`state=ENDED` 用于"往期活动"：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 3,
        "title": "苏绣藏品鉴赏（已结束）",
        "startTime": "2026-11-27T19:08:38+08:00",
        "endTime": "2026-11-27T21:08:38+08:00",
        "capacity": 15,
        "signupCount": 0,
        "remaining": 15,
        "fee": 0.00,
        "auditStatus": "PASSED",
        "state": "ENDED",
        "stateLabel": "已结束",
        "signupOpen": false
      }
    ],
    "total": 1,
    "page": 1,
    "size": 50
  },
  "traceId": "..."
}
```

### 3.5 活动详情（可带 token）

```http
GET {{baseUrl}}/public/activities/1
Authorization: Bearer {{accessToken}}   # 可省略
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "title": "苏绣双面绣体验课 · 平江路",
    "content": "<p>适合零基础。现场提供绷架、真丝面料与 12 色蚕丝线，成品可带走。</p>",
    "inheritorId": 1,
    "inheritorName": "陈守拙",
    "projectId": 1,
    "projectName": "苏绣",
    "locationName": "平江路非遗工坊",
    "address": "江苏省苏州市姑苏区平江路 88 号",
    "lng": 120.632000,
    "lat": 31.317000,
    "startTime": "2026-12-17T19:08:38+08:00",
    "endTime": "2026-12-17T22:08:38+08:00",
    "signupStart": "2026-12-06T19:08:38+08:00",
    "signupEnd": "2026-12-14T19:08:38+08:00",
    "capacity": 20,
    "signupCount": 1,
    "remaining": 19,
    "fee": 128.00,
    "contact": "0512-88886666",
    "auditStatus": "PASSED",
    "reviewComment": "课程说明完整，同意发布",
    "reviewedAt": "2026-12-05T19:08:38+08:00",
    "state": "UPCOMING",
    "stateLabel": "即将开始",
    "signupOpen": true,
    "mySignup": {
      "id": 1,
      "activityId": 1,
      "activityTitle": "苏绣双面绣体验课 · 平江路",
      "activityStartTime": "2026-12-17T19:08:38+08:00",
      "signupNo": "SU20261207000001",
      "status": "SIGNED_UP",
      "statusLabel": "已报名",
      "accountId": 3,
      "accountName": null,
      "phone": null,
      "remark": "希望安排靠窗位置",
      "checkedInAt": null,
      "createdAt": "2026-12-07T19:08:38+08:00"
    },
    "createdAt": "2026-12-07T19:08:38+08:00"
  },
  "traceId": "..."
}
```

游客请求时 `mySignup` 为 `null`（实测确认）。

### 3.6 发布活动（传承人）

```http
POST {{baseUrl}}/inheritor/activities
Authorization: Bearer {{inheritorToken}}
Content-Type: application/json

{
  "title": "现场签到演示场",
  "summary": "用于验证签到时间窗",
  "content": "<p>演示</p>",
  "locationName": "苏州刺绣研究所",
  "address": "景德路 274 号",
  "startTime": "2026-12-07T18:59:18+08:00",
  "endTime": "2026-12-07T21:09:18+08:00",
  "signupStart": "2026-12-06T19:09:18+08:00",
  "signupEnd": "2026-12-07T20:09:18+08:00",
  "capacity": 3,
  "fee": 0
}
```

> 时间统一用带偏移量的 ISO-8601（`+08:00`），与出参格式一致，前端不必记两套格式。

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 4,
    "title": "现场签到演示场",
    "inheritorId": 1,
    "inheritorName": "陈守拙",
    "locationName": "苏州刺绣研究所",
    "address": "景德路 274 号",
    "startTime": "2026-12-07T18:59:18+08:00",
    "endTime": "2026-12-07T21:09:18+08:00",
    "signupStart": "2026-12-06T19:09:18+08:00",
    "signupEnd": "2026-12-07T20:09:18+08:00",
    "capacity": 3,
    "signupCount": 0,
    "remaining": 3,
    "auditStatus": "PENDING",
    "state": "ONGOING",
    "stateLabel": "进行中",
    "signupOpen": false,
    "createdAt": "2026-12-07T19:09:18+08:00"
  },
  "traceId": "..."
}
```

注意 `signupOpen=false`：活动还没过审，即使时间窗开着也不能报名。

时间窗非法：

```json
{ "code": 40001, "message": "报名截止时间不能晚于活动结束时间", "traceId": "6f704fab8d0b" }
```

待审时前台不可见：

```json
{ "code": 40401, "message": "活动不存在或未通过审核", "traceId": "f6aa051ec3b0" }
```

### 3.7 报名

```http
POST {{baseUrl}}/user/activities/4/signup
Authorization: Bearer {{accessToken}}
Content-Type: application/json

{ "remark": "提前十分钟到" }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 2,
    "activityId": 4,
    "activityTitle": "现场签到演示场",
    "activityStartTime": "2026-12-07T18:59:18+08:00",
    "signupNo": "SU20261207625160",
    "status": "SIGNED_UP",
    "statusLabel": "已报名",
    "accountId": 3,
    "remark": "提前十分钟到",
    "createdAt": "2026-12-07T19:09:19+08:00"
  },
  "traceId": "..."
}
```

重复报名：

```json
{ "code": 40904, "message": "你已报名该活动", "traceId": "f318b2e36d16" }
```

名额已满：

```json
{ "code": 40901, "message": "名额已满", "traceId": "177954034bfc" }
```

报名截止 / 未开始 / 活动已结束，都是 409，只是提示语不同：

```json
{ "code": 40901, "message": "报名尚未开始", "traceId": "..." }
{ "code": 40901, "message": "报名已截止", "traceId": "..." }
{ "code": 40901, "message": "活动已结束，不能报名", "traceId": "..." }
```

### 3.8 报名名单（传承人）

```http
GET {{baseUrl}}/inheritor/activities/4/signups
Authorization: Bearer {{inheritorToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 2,
        "activityId": 4,
        "activityTitle": "现场签到演示场",
        "activityStartTime": "2026-12-07T18:59:18+08:00",
        "signupNo": "SU20261207625160",
        "status": "SIGNED_UP",
        "statusLabel": "已报名",
        "accountId": 3,
        "accountName": "演示用户",
        "remark": "提前十分钟到",
        "createdAt": "2026-12-07T19:09:19+08:00"
      }
    ],
    "total": 1,
    "page": 1,
    "size": 20
  },
  "traceId": "..."
}
```

名单里 `phone` 返回**原值**（现场要按手机号找人，脱敏会让人核不了）。

### 3.9 签到

```http
POST {{baseUrl}}/inheritor/signups/2/checkin
Authorization: Bearer {{inheritorToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 2,
    "activityId": 4,
    "activityTitle": "现场签到演示场",
    "signupNo": "SU20261207625160",
    "status": "CHECKED_IN",
    "statusLabel": "已签到",
    "accountId": 3,
    "accountName": "演示用户",
    "remark": "提前十分钟到",
    "checkedInAt": "2026-12-07T19:09:19+08:00",
    "createdAt": "2026-12-07T19:09:19+08:00"
  },
  "traceId": "..."
}
```

签到时间窗之外：

```json
{ "code": 40901, "message": "签到尚未开始，活动开始前 60 分钟开放签到", "traceId": "..." }
{ "code": 40901, "message": "签到已结束，请在活动结束后 24 小时内补签", "traceId": "..." }
```

重复签到与已签到后取消：

```json
{ "code": 40901, "message": "该报名已签到", "traceId": "e84a07446f01" }
{ "code": 40901, "message": "已签到的报名不能取消", "traceId": "814fa7cc00e8" }
```

### 3.10 我的报名

```http
GET {{baseUrl}}/user/signups?size=5
Authorization: Bearer {{accessToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 3, "activityId": 5, "activityTitle": "满员演示场",
        "activityStartTime": "2026-12-07T18:59:20+08:00",
        "signupNo": "SU20261207534414",
        "status": "SIGNED_UP", "statusLabel": "已报名",
        "accountId": 3, "createdAt": "2026-12-07T19:09:20+08:00"
      },
      {
        "id": 2, "activityId": 4, "activityTitle": "现场签到演示场",
        "status": "CHECKED_IN", "statusLabel": "已签到",
        "remark": "提前十分钟到",
        "checkedInAt": "2026-12-07T19:09:19+08:00",
        "createdAt": "2026-12-07T19:09:19+08:00"
      }
    ],
    "total": 3, "page": 1, "size": 5
  },
  "traceId": "..."
}
```

## 4. 错误码

| code | HTTP | 触发条件 | 前端处理建议 |
|------|------|----------|--------------|
| 40001 | 400 | 参数校验（标题为空、时间窗倒置、报名截止晚于活动结束、名额 < 1） | 直接展示 `message`，定位到对应字段 |
| 40101 | 401 | 未登录 | 先静默刷新，失败再跳登录 |
| 40301 | 403 | 角色不足（普通用户发活动、非管理员进后台） | 隐藏入口 |
| 40302 | 403 | 资源不属于自己（他人活动的名单、他人报名） | 提示并返回列表 |
| 40401 | 404 | 资讯/活动不存在、资讯未发布、活动未过审 | 显示"内容不存在或已下架" |
| 40901 | 409 | 状态冲突（发布无正文、报名未开始/已截止/已满、签到时间窗、已签到不能取消、有人报名不能删活动） | 展示 `message`；**刷新数据**而不是重试 |
| 40904 | 409 | 重复报名（同一活动仍处于已报名/已签到） | 提示"你已报名"，并把按钮改成"已报名" |

## 5. 状态与规则

### 资讯

```
新增 → DRAFT ──发布(需正文)──→ PUBLISHED ──下架──→ OFFLINE
                                 ↑                    │
                                 └──────重新发布───────┘
```

前台只返回 `PUBLISHED`；`DRAFT` 与 `OFFLINE` 一律 404。

### 活动

```
新建 → PENDING ──通过──→ PASSED（前台可见、可报名）
         │                  │
         └──驳回──→ REJECTED └── 修改内容 ──→ 退回 PENDING
```

报名状态：

```
SIGNED_UP ──签到──→ CHECKED_IN
    │                   │
    └──取消──→ CANCELLED└──（已签到不可取消）
                  │
                  └──窗口内重新报名──→ SIGNED_UP（复用同一条记录）
```

### 时间窗规则（三层校验）

| 层 | 规则 |
|----|------|
| 数据库 | `end_time > start_time`、`signup_end > signup_start`、`signup_end <= end_time`、`capacity > 0` |
| Service | 同上，但给中文提示（否则用户看到的是约束名） |
| 报名时 | 当前时间必须落在 `[signup_start, signup_end]` 且早于 `end_time` |

### 名额规则

- 报名占用名额用**条件 UPDATE**（`signup_count < capacity`），影响行数为 0 即"名额已满"
- 取消释放名额（条件 `signup_count > 0`，防止并发取消减成负数）
- 名额不能改到小于已报名人数（`409`），否则已报名的人会指向不存在的位置

### 归属与权限

- 名单与签到只能由**该活动的主办传承人**操作，其他人 `403 / 40302`
- 取消报名只能取消自己的，`403 / 40302`
- 报名时路径里没有账号 ID，当前账号由登录态决定

### 边界值

| 项 | 规则 |
|----|------|
| 分页 `size` | 上限 100 |
| 标题 | ≤ 150 字；资讯正文 ≤ 50000 字，活动详情 ≤ 20000 字 |
| 名额 | `1 ≤ capacity`；单次报名 1 人（不支持"带家属"） |
| 费用 | `numeric(10,2)`，两位小数，仅展示 |
| 签到窗口 | 活动开始前 60 分钟 ~ 结束后 24 小时 |
| 报名号 | `SU` + `yyyyMMdd` + 6 位随机数，唯一 |

## 6. 前端实现建议

### 需要缓存的字典

- `ActivityState` / `SignupStatus` / `PublishStatus`：**后端已给 `stateLabel`、`statusLabel`**，直接显示，不要在前端再写一套中文映射

### 列表与搜索

- 资讯列表：默认 `size=10`；卡片用 `cover` `title` `summary` `author` `createdAt`；`top=true` 的项加标记
- 活动列表：建议做两个 tab —— **「进行中/即将开始」走默认参数**，「往期」走 `state=ENDED`。默认参数已经排除已结束，不需要前端再过滤
- `keyword` 搜索防抖 300ms，且必须 `encodeURIComponent`
- 活动卡片直接读 `state` + `stateLabel` + `signupOpen`，不要用本地时间自己判断

### 字段处理

- 后端已格式化：`stateLabel`、`statusLabel`、`startTime` 等（带 `+08:00`）
- `remaining` 与 `signupOpen` 是后端算好的，**不要自己用 capacity - signupCount 重算**（时钟偏差会导致显示"还能报名"却报不上）
- `fee` 是 number，展示用 `toFixed(2)`；`0.00` 显示成"免费"
- `lng` / `lat` 是 GCJ-02（腾讯地图），直接喂给地图组件；不要拿去和 GPS 坐标混用
- `signupNo` 是现场核验凭证，详情页建议做复制按钮

### 交互分支

- **报名按钮**按 `signupOpen` + `mySignup.status` 决定：
  - `signupOpen=true` 且无 `mySignup` → "立即报名"
  - `mySignup.status=SIGNED_UP` → "已报名（可取消）"
  - `mySignup.status=CHECKED_IN` → "已签到"
  - `mySignup.status=CANCELLED` 且 `signupOpen` → "重新报名"
  - `signupOpen=false` → 置灰，按 `state` 显示"已结束"/"名额已满"/"报名未开始"
- **取消报名**要二次确认，文案说明"取消后名额会释放，可能被他人占用"
- **签到页**建议做成扫码/输报名号核验：先按名单找到 `signupNo`，再调签到接口
- **资讯正文**是富文本，渲染时需做 XSS 过滤；`videoUrl` 为空时不渲染播放器

### 空态 / 加载态 / 错误态

- 活动「往期」为空：文案"还没有往期活动"
- 资讯空态："暂无资讯，先去逛逛非遗项目"
- 报名失败 409：**必须刷新活动详情**，因为名额或时间窗已经变了

### 答辩演示脚本

1. 前台资讯列表 → 详情（看浏览量从 0 变 1）
2. 后台新建资讯 → 不填正文发布失败 → 补正文 → 发布 → 前台可见 → 下架 → 前台 404
3. 传承人发布一场"1 小时后开始"的活动 → 管理员审核通过 → 前台可见（`state=ONGOING`）
4. 买家报名 → 名额减 1 → 再报一次 40904 → 取消 → 名额回补 → 重新报名（同一条记录）
5. 传承人看名单 → 签到 → 买家"我的报名"显示"已签到" → 再取消报 409
6. 另一传承人访问该名单 → 403
