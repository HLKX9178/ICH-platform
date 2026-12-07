# 接口文档 · 账号与档案（account）

> 示例响应均为本地实跑结果（2026-12-07，`http://localhost:7245`），仅截断 token。
> 对应测试集：`server-api/http/02-account.http`
> 认证相关（登录/刷新/退出/me）见 `接口文档-auth.md`，本文不重复。

## 1. 模块职责

负责**账号的创建与自我维护**，以及**管理员对账号的治理**：

- 注册（普通用户 / 传承人入驻申请）
- 个人资料查看与修改
- 修改自己的密码
- 传承人维护自己的档案（含"改了要重新审核"的规则）
- 后台：账号列表、启用/禁用、重置密码

不负责：登录与令牌（`auth` 模块）、传承人审核通过/驳回（`admin` 审核队列，下一批）、文件上传（`file` 能力，随作品模块落地）。

## 2. 接口清单

| 方法 | 路径 | 权限 | 说明 | 对应页面 |
|------|------|------|------|----------|
| POST | `/auth/register` | 公开 | 普通用户注册 | 前台-注册页 |
| POST | `/auth/register/inheritor` | 公开 | 传承人入驻申请 | 前台-传承人入驻页 |
| GET | `/account/profile` | 登录 | 查看个人资料 | 前台/后台-个人资料 |
| POST | `/account/profile` | 登录 | 更新个人资料 | 前台/后台-编辑资料 |
| POST | `/account/password` | 登录 | 修改密码 | 前台/后台-安全设置 |
| GET | `/inheritor/profile` | INHERITOR / ADMIN | 查看我的传承人档案 | 传承人工作台-我的档案 |
| POST | `/inheritor/profile` | INHERITOR / ADMIN | 更新我的传承人档案 | 传承人工作台-编辑档案 |
| GET | `/admin/accounts` | ADMIN | 账号分页列表 | 后台-账号管理 |
| POST | `/admin/accounts/{id}/status` | ADMIN | 启用 / 禁用 | 后台-账号管理 |
| POST | `/admin/accounts/{id}/password/reset` | ADMIN | 重置密码 | 后台-账号管理 |

## 3. 请求与响应示例

### 3.1 注册普通用户

```http
POST /auth/register
Content-Type: application/json

{ "username": "zhang33812", "password": "User@123456", "nickname": "张同学" }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": { "accountId": 4, "username": "zhang33812", "role": "USER" },
  "traceId": "08773aba13b0"
}
```

`auditStatus` 只在传承人注册时出现（`null` 被省略）。

用户名重复（HTTP 409）：

```json
{ "code": 40905, "message": "用户名已被占用", "traceId": "0cb828f84433" }
```

密码不合规（HTTP 400）：

```json
{ "code": 40001, "message": "密码需 8–20 位，且同时包含字母和数字", "traceId": "6bef21d42150" }
```

### 3.2 传承人入驻申请

```http
POST /auth/register/inheritor
Content-Type: application/json

{
  "username": "li33812",
  "password": "Inherit@123456",
  "realName": "李慕白",
  "gender": "MALE",
  "birthDate": "1972-09-08",
  "regionCode": "330100",
  "practiceYears": 30,
  "bio": "少年随师学艺",
  "fieldCodes": ["EMBROIDERY", "FOLK_ART"]
}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "accountId": 5,
    "username": "li33812",
    "role": "INHERITOR",
    "auditStatus": "PENDING"
  },
  "traceId": "035f0f60c4af"
}
```

> 注册成功不会自动登录。前端应跳到登录页并提示"申请已提交，审核通过后可在工作台维护档案"。

### 3.3 查看我的传承人档案

```http
GET /inheritor/profile
Authorization: Bearer <inheritorToken>
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 2,
    "realName": "李慕白",
    "gender": "MALE",
    "birthDate": "1972-09-08",
    "regionCode": "330100",
    "practiceYears": 30,
    "bio": "少年随师学艺",
    "auditStatus": "PENDING",
    "fieldCodes": ["EMBROIDERY", "FOLK_ART"]
  },
  "traceId": "4976225fabba"
}
```

未提交申请（HTTP 404）：

```json
{ "code": 40401, "message": "尚未提交传承人入驻申请", "traceId": "..." }
```

### 3.4 个人资料

```http
GET /account/profile
Authorization: Bearer <userToken>
```

```json
{ "code": 0, "message": "ok", "data": { "nickname": "张同学" }, "traceId": "9a0ce551f9f7" }
```

更新：

```http
POST /account/profile
Authorization: Bearer <userToken>
Content-Type: application/json

{ "nickname": "张老师", "phone": "13800138000", "email": "zhang@example.com", "gender": "MALE", "regionCode": "330100" }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "nickname": "张老师",
    "phone": "13800138000",
    "email": "zhang@example.com",
    "gender": "MALE",
    "regionCode": "330100"
  },
  "traceId": "2d02ca37d2fe"
}
```

手机号格式错误（HTTP 400）：

```json
{ "code": 40001, "message": "请输入正确的 11 位手机号", "traceId": "12c4b9e07ec3" }
```

### 3.5 修改密码

```http
POST /account/password
Authorization: Bearer <userToken>
Content-Type: application/json

{ "oldPassword": "User@123456", "newPassword": "User@654321" }
```

```json
{ "code": 0, "message": "ok", "traceId": "51dc4aa5d4ec" }
```

旧密码不正确（HTTP 401）：

```json
{ "code": 40104, "message": "当前密码不正确", "traceId": "efd33b5e48f5" }
```

> 改密成功后该账号**全部刷新令牌被吊销**。前端应清掉本地状态并跳登录页，不要继续用旧 access 调业务接口（它最多还能活 15 分钟）。

### 3.6 后台账号列表

```http
GET /admin/accounts?page=1&size=5
Authorization: Bearer <adminToken>
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 5, "username": "li33812", "role": "INHERITOR", "status": "ENABLED",
        "displayName": "李慕白",
        "lastLoginAt": "2026-12-07T16:56:54+08:00",
        "createdAt": "2026-12-07T16:56:53+08:00"
      },
      {
        "id": 1, "username": "admin", "role": "ADMIN", "status": "ENABLED",
        "displayName": "admin",
        "lastLoginAt": "2026-12-07T16:56:54+08:00",
        "createdAt": "2026-12-07T16:35:03+08:00"
      }
    ],
    "total": 5, "page": 1, "size": 5
  },
  "traceId": "65a6cb03e81c"
}
```

支持的查询参数：

| 参数 | 说明 | 示例 |
|------|------|------|
| `keyword` | 用户名模糊匹配，不区分大小写 | `?keyword=li` |
| `role` | `USER` / `INHERITOR` / `ADMIN` | `?role=INHERITOR` |
| `status` | `ENABLED` / `DISABLED` | `?status=ENABLED` |
| `page` | 从 1 起 | `?page=2` |
| `size` | 默认 10，超过 100 截断 | `?size=500` → 实际 100 |

### 3.7 启用 / 禁用

```http
POST /admin/accounts/4/status
Authorization: Bearer <adminToken>
Content-Type: application/json

{ "status": "DISABLED" }
```

```json
{ "code": 0, "message": "ok", "traceId": "980453acc40a" }
```

被禁用账号再登录（HTTP 401）：

```json
{ "code": 40103, "message": "账号已被禁用，请联系管理员", "traceId": "800c9cbb3b23" }
```

禁用自己（HTTP 409）：

```json
{ "code": 40901, "message": "不能禁用自己的账号", "traceId": "36a36d488353" }
```

### 3.8 重置密码

```http
POST /admin/accounts/4/password/reset
Authorization: Bearer <adminToken>
Content-Type: application/json

{ "newPassword": "Reset@2026" }
```

```json
{ "code": 0, "message": "ok", "traceId": "1a9bf3559b8f" }
```

## 4. 错误码

| code | HTTP | 触发条件 | 前端处理建议 |
|------|------|----------|--------------|
| 40001 | 400 | 用户名/密码不合规、手机号格式错 | 直接展示 `message`，定位到对应字段 |
| 40104 | 401 | 改密时旧密码不正确 | 提示"当前密码不正确" |
| 40301 | 403 | 普通用户调传承人/管理接口 | 按角色隐藏入口，不要靠接口报错兜底 |
| 40401 | 404 | 账号不存在；尚未提交传承人申请 | 引导去申请页 |
| 40901 | 409 | 管理员试图禁用自己；状态不允许 | 提示并刷新列表 |
| 40905 | 409 | 用户名已被占用 | 聚焦用户名字段，提示换一个 |

## 5. 状态与规则

### 账号状态

```
ENABLED ⇄ DISABLED      （管理员操作；禁用即吊销全部 refresh token）
```

- 账号**不删除**：历史订单、评论、作品都要靠它关联；
- 禁用后 access token 最多再活 15 分钟，refresh 立即失效；
- 管理员不能禁用自己。

### 传承人档案审核

```
PENDING ──通过──► PASSED ──被本人修改──► PENDING（重新审核）
   └────驳回──► REJECTED ──被本人修改──► PENDING
```

- 注册即 `PENDING`；
- 已被本人修改时，上一轮的 `reviewComment` / `reviewerId` / `reviewedAt` 会被清空；
- 前台只展示 `PASSED` 的档案（由后续 `heritage` 模块的公开接口过滤）。

### 归属与越权

- `/account/**`、`/inheritor/profile` 都**不接受账号 ID**，只作用于当前登录者；
- 这是刻意的：没有可传的 ID，就不存在"忘了校验归属"的漏洞；
- 管理端接口靠路径规则 + `@PreAuthorize("hasRole('ADMIN')")` 双保险。

### 密码规则

8–20 位，必须同时含字母和数字，允许 `!@#$%^&*()_+=.,?-`。

上限 20 不是安全考虑：BCrypt 只取前 72 字节，放太长会让用户误以为"越长越安全"。

## 6. 前端实现建议

### 6.1 注册表单

- 用户名实时校验格式（4–20 位字母数字下划线），失焦时调一次后端做重名提示更友好，但要防抖；
- 密码输入时**实时提示"还需含数字"**，不要等提交后弹 400；
- 传承人入驻表单字段多，按"账号信息 / 个人信息 / 从艺经历"三段分步，避免一屏塞满；
- 提交成功后统一跳登录页，不要自动登录（否则用户会以为已经能进工作台）。

### 6.2 个人资料

- 首次进入可能只返回 `nickname`（其余字段为空），表单要能接受缺字段；
- `gender` 是枚举 `MALE` / `FEMALE` / `UNKNOWN`，前端自行映射中文标签；
- 头像走上传接口拿相对路径再提交，接口本身不接收文件。

### 6.3 传承人档案

- 顶部固定展示审核状态徽章：`PENDING` 黄、`PASSED` 绿、`REJECTED` 红；
- `REJECTED` 时把 `reviewComment` 显示在表单上方，而不是弹窗——用户需要边看边改；
- 表单里提示"修改已通过的档案会重新进入审核"，避免用户以为改完立即生效；
- `fieldCodes` 是多选，提交时传完整数组（整组替换语义），不要只传新增项。

### 6.4 后台账号管理

- 列表列建议：展示名 / 用户名 / 角色 / 状态 / 最近登录 / 创建时间 / 操作；
- `displayName` 可能等于用户名（管理员账号没有资料），别把它当"真实姓名"用；
- 禁用是破坏性操作，必须二次确认，并在确认框里写清"该账号会立即下线"；
- 重置密码后提示管理员"请通过安全渠道告知对方，对方需重新登录"；
- `size` 传超会被静默截断为 100，前端分页控件应自己限制在 100 以内。

### 6.5 空态 / 加载态

- 账号列表空态："没有匹配的账号，试试清空筛选条件"；
- 传承人档案为空（未申请）：整页替换为引导卡片 + "去提交入驻申请"按钮，不要显示空表单。
