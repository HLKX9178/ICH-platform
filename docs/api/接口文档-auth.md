# 接口文档 · 认证（auth）

> 示例响应均为本地实跑结果（2026-12-07，`http://localhost:7245`），仅将 `accessToken` 截断显示。
> 对应测试集：`server-api/http/01-auth.http`
> 前端按本文档开发。文档与代码不一致时以本文档为准，并向后端提 issue。

## 1. 模块职责

负责**身份的建立、续期与销毁**：登录换令牌、刷新续期、退出吊销、查询当前登录者。

不负责：注册、改密、找回密码（属 `account` 模块，下一批交付）；也不负责业务接口的权限判断（由各模块的 `@PreAuthorize` 与归属校验负责）。

## 2. 接口清单

| 方法 | 路径 | 权限 | 说明 | 对应页面 |
|------|------|------|------|----------|
| POST | `/auth/login` | 公开 | 用户名密码登录，返回 accessToken 并下发 refresh Cookie | 后台-登录页、前台-登录弹窗 |
| POST | `/auth/refresh` | 公开（靠 Cookie） | 用 refresh Cookie 换新的一对令牌 | 全局（页面初始化时静默调用） |
| POST | `/auth/logout` | 公开（靠 Cookie） | 吊销当前 refresh 令牌并清 Cookie | 后台-顶栏退出、前台-个人中心 |
| GET | `/auth/me` | 登录 | 当前登录者信息 | 全局（刷新页面后恢复上下文） |

## 3. 请求与响应示例

### 3.1 登录

```http
POST /auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "Admin@123456"
}
```

成功（HTTP 200）：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9.eyJpc3MiOiJpY2gtcGxhdGZvcm0i...（已截断）",
    "tokenType": "Bearer",
    "expiresIn": 900,
    "accountId": 1,
    "username": "admin",
    "role": "ADMIN"
  },
  "traceId": "d459a75b6cc2"
}
```

同时下发 Cookie（`HttpOnly`，JS 读不到，这是设计而非疏漏）：

```
Set-Cookie: refresh_token=<32 字节随机串>; Path=/auth; Max-Age=604800; Expires=Mon, 14 Dec 2026 08:35:14 GMT; HttpOnly; SameSite=Lax
```

密码错误（HTTP 401）：

```json
{ "code": 40104, "message": "用户名或密码错误", "traceId": "da4f9d61f9c1" }
```

用户名不存在（HTTP 401，**与密码错误完全一致**）：

```json
{ "code": 40104, "message": "用户名或密码错误", "traceId": "947c6084e953" }
```

参数为空（HTTP 400，`message` 直接是第一条校验失败的提示）：

```json
{ "code": 40001, "message": "请输入密码", "traceId": "ecbb03399767" }
```

### 3.2 刷新令牌

```http
POST /auth/refresh
Cookie: refresh_token=<登录时下发的值>
```

成功（HTTP 200）：响应体与登录完全一致，同时**下发新的 refresh Cookie**。

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...（已截断）",
    "tokenType": "Bearer",
    "expiresIn": 900,
    "accountId": 1,
    "username": "admin",
    "role": "ADMIN"
  },
  "traceId": "124b885bd321"
}
```

失败（HTTP 401）：Cookie 缺失、已吊销、已过期、或被重放，统一返回：

```json
{ "code": 40101, "message": "请先登录", "traceId": "701c357e4309" }
```

> 重放（同一枚 refresh 用第二次）会**连带吊销该账号全部令牌**，此后再刷新也返回 40101。这是有意为之：宁可让用户重登一次，也不让泄漏的凭证继续可用。

### 3.3 退出登录

```http
POST /auth/logout
Cookie: refresh_token=<当前值>
```

成功（HTTP 200，无 `data` 字段）：

```json
{ "code": 0, "message": "ok", "traceId": "095f382c181d" }
```

重复调用同样返回 200（幂等）。

### 3.4 当前登录者

```http
GET /auth/me
Authorization: Bearer <accessToken>
```

成功（HTTP 200）：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "username": "admin",
    "role": "ADMIN",
    "status": "ENABLED",
    "lastLoginAt": "2026-12-07T16:35:15+08:00"
  },
  "traceId": "52aad7ba8ef8"
}
```

未登录 / 令牌无效（HTTP 401）：

```json
{ "code": 40101, "message": "请先登录", "traceId": "d562c3c81234" }
```

## 4. 错误码

| code | HTTP | 触发条件 | 前端处理建议 |
|------|------|----------|--------------|
| 40001 | 400 | 用户名或密码为空、超长 | 直接展示 `message` |
| 40101 | 401 | 未带 token、token 伪造或已吊销、refresh 无效 | 跳登录页；若发生在 `refresh` 上则不再重试 |
| 40102 | 401 | access token 过期 | **先调一次 `/auth/refresh`**，成功则重放原请求，失败才跳登录 |
| 40103 | 401 | 账号被禁用 | 提示"账号已被禁用"，不跳登录（避免死循环） |
| 40104 | 401 | 用户名或密码错误 | 提示"用户名或密码错误"，不清空已输入的用户名 |
| 42901 | 429 | 同一用户名 + IP 连续失败 5 次 | 展示 `message`（含剩余分钟数），禁用提交按钮 |

## 5. 状态与规则

### 令牌生命周期

```
登录 ──► access(15min, 内存) + refresh(7d, HttpOnly Cookie)
          │
          ├─ access 过期 ──► POST /auth/refresh（轮换）──► 新 access + 新 refresh
          │                                             旧 refresh 立即失效
          ├─ refresh 被重放 ──► 吊销该账号全部令牌 ──► 强制重登
          └─ 退出 ──► 吊销当前 refresh + 清 Cookie
```

### 两个令牌的存放位置不能互换

| 令牌 | 存放 | 原因 |
|------|------|------|
| accessToken | 前端内存（Pinia） | 要放进请求头，JS 必须能读；放 localStorage 会被 XSS 直接取走，且无法随页面关闭失效 |
| refreshToken | `HttpOnly` Cookie，`Path=/auth` | 不该被 JS 读到；`Path=/auth` 让它只出现在刷新和退出请求里，减少被复制的机会 |

### 并发与多端

同一账号可在多个浏览器/设备同时登录，互不影响。**刷新是单次有效的**：同一页面若并发发起两次 `refresh`，第二次会拿到 401 并触发全量吊销。前端必须保证同一时刻只有一个刷新请求在飞（见 §6.3）。

### 限流

同一「用户名 + IP」连续失败 5 次，锁 10 分钟。锁定期间即使密码正确也返回 429。成功登录会清零计数。

## 6. 前端实现建议

### 6.1 页面初始化顺序

```
1. 读内存里的 accessToken —— 页面刷新后必然为空
2. 调 POST /auth/refresh（带上 Cookie）
   成功 → 拿到 accessToken 存入 Pinia → 调 GET /auth/me → 渲染
   失败 → 清状态 → 跳登录页
3. 不要先渲染再补请求：否则首屏会闪一下"未登录"再跳回来
```

### 6.2 请求拦截器

- 除 `/auth/login`、`/auth/refresh` 外，统一加 `Authorization: Bearer ${accessToken}`；
- 必须带 `withCredentials: true`，否则 Cookie 不会发送，刷新永远 401；
- 收到 `40102` 时先尝试一次刷新再重放原请求；收到 `40101` 不重试，直接跳登录。

### 6.3 刷新要用单飞（single-flight）

```js
let refreshing = null

function refreshOnce() {
  if (!refreshing) {
    refreshing = http.post('/auth/refresh').finally(() => { refreshing = null })
  }
  return refreshing
}
```

不加这段，列表页并发 5 个请求同时 401，就会同时发 5 次刷新——第 2 次起全部失败，用户被强制登出。

### 6.4 需要缓存的字典

无。`role` 与 `status` 是固定枚举，可直接用字符串：

| 字段 | 取值 |
|------|------|
| `role` | `USER` / `INHERITOR` / `ADMIN` |
| `status` | `ENABLED` / `DISABLED` |

建议前端封装 `hasRole('ADMIN')` 之类的判断，不要在模板里散落字符串比较。

### 6.5 字段处理

- 后端已格式化、前端直接显示：`lastLoginAt`（已带 `+08:00`，`new Date()` 可直接解析）；
- `expiresIn` 单位是**秒**，不是毫秒；
- 响应里没有 `data` 字段出现在 `logout` 与错误响应中（`null` 会被省略），判空时用 `res.body.data ?? null`。

### 6.6 交互分支

- 登录按钮提交后立即禁用，等响应回来再恢复——否则连点两次会产生两条 refresh 记录；
- 登录失败**不要清空密码框**之外的输入，方便用户只改密码；
- 429 时把 `message` 原样展示（里面带"请 X 分钟后再试"），不要自己算倒计时。

### 6.7 空态 / 加载态 / 错误态

- 登录页加载态：按钮内 loading，不遮罩整页；
- 静默刷新失败属于正常路径（用户第一次访问就是这样），不要弹错误提示，直接跳登录；
- 网络异常（无响应）与 401 要分开处理：前者提示"网络异常，请重试"，后者才跳登录。
