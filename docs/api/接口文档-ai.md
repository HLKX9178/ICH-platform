# 接口文档 · AI（ai）

> 本文档由后端在模块完成时产出，示例响应均为真实运行结果（本地 PG16 + pgvector，本服务实跑抓取）。
> 对应测试集：`server-api/http/08-ai.http`（18 步，可从上往下直接跑）
> 前端按本文档开发，字段以"响应示例"为准；文档与代码不一致时以文档为准并提 issue。

## 1. 模块职责

负责四件事：**流式问答（RAG）**、**拍图识非遗**、**会话历史**、**后台知识库运维**。

边界：

- 只依据**站内资料**回答。资料没覆盖的内容，回答会明确说"站内资料暂未收录"，不做开放域闲聊；
- **不开放自由 SQL**。若模型需要结构化数据，只能调用白名单里的 5 个只读工具（搜项目、查项目、列传承人、列活动、搜商品），参数有 schema 校验；
- **图片不进向量库**。检索依赖识别出的文字关键词，图片只在当次请求的对话上下文里使用，**不落库**（base64 存库会让单条消息膨胀到几 MB）；
- 不负责内容的增删改 —— 切片是正文的派生结果，内容改了靠定时任务重建索引，后台不提供"编辑切片"。

### 运行模式（前端必须处理）

| 模式 | 触发条件 | 行为 |
|---|---|---|
| `remote` | 配好 `DEEPSEEK_API_KEY` + `SILICONFLOW_API_KEY`，或 `AI_MODE=remote` | DeepSeek 流式生成 + bge-m3 向量检索 |
| `offline` | 缺任一密钥（`AI_MODE=auto` 时） | 向量退化为字符哈希，回答由站内原文**抽取**生成，`meta` 事件里标 `offline:true` |

离线模式不是"接口坏了"：整条链路（检索、引用、落库、会话）都真实工作，只是回答质量明显低。前端应据 `meta.mode` 显示"演示模式"角标，避免用户误判模型能力。

## 2. 接口清单

| 方法 | 路径 | 权限 | 说明 | 对应页面 |
|------|------|------|------|----------|
| POST | `/api/ai/chat` | 登录 | 流式问答（SSE） | 前台 AI 助手对话页 / 首页悬浮入口 |
| POST | `/api/ai/identify` | 公开（按 IP 限流） | 拍图识非遗，返回结构化卡片 | 前台"拍图识非遗"页 / 小程序相机页 |
| GET | `/api/ai/sessions` | 登录 | 我的会话分页 | 对话页左侧历史列表 |
| GET | `/api/ai/sessions/{id}/messages` | 登录 | 会话消息分页（含引用快照） | 打开某个历史会话 |
| POST | `/api/ai/sessions/{id}/delete` | 登录 | 删除会话（消息级联删） | 历史列表项的操作菜单 |
| GET | `/admin/ai/chunks` | ADMIN | 切片分页 | 后台 · 知识库管理 |
| GET | `/admin/ai/stats` | ADMIN | 各类型切片数 | 后台 · 知识库概览 |
| POST | `/admin/ai/reindex` | ADMIN | 全量重建索引 | 后台 · 重建按钮（答辩前一键重跑） |
| POST | `/admin/ai/reindex/{sourceType}/{sourceId}` | ADMIN | 单条重建 | 后台 · 内容详情页的"更新到知识库" |
| GET | `/admin/ai/sessions` | ADMIN | 全部会话分页（含游客） | 后台 · 会话排查（"答歪了"时看这里） |

`sourceType` 取值：`PROJECT` / `INHERITOR` / `WORK` / `ARTICLE` / `ACTIVITY` / `PRODUCT`。

## 3. 请求与响应示例

### 3.1 流式问答

```http
POST {{baseUrl}}/api/ai/chat
Authorization: Bearer {{userToken}}
Content-Type: application/json

{ "question": "苏绣的工艺特点是什么？" }
```

请求体字段：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `question` | string | 是 | 问题，≤2000 字，不能全空白 |
| `sessionId` | number | 否 | 传了就续这个会话；不传新建 |
| `images` | string[] | 否 | base64 data URL，最多 3 张；只在本次请求内使用 |

**不要显式设置 `Accept: text/event-stream`**。服务端返回值本身就会输出 `text/event-stream`；一旦把 `Accept` 限定死，参数校验失败时无法返回 JSON 错误体，会变成 406。

响应为 SSE 文本流，事件顺序固定：`meta → delta* → (tool* → delta*)* → sources → done`，异常时以 `error` 结尾。

```
event:meta
data:{"sessionId":17,"messageId":39,"mode":"offline","offline":true,"note":"未配置模型密钥，当前为离线演示模式：回答由站内原文抽取生成，质量低于真实模型"}

event:delta
data:{"text":"根据站内资料，可以这样理解：\n\n[1] 苏绣：以"}

event:delta
data:{"text":"针代笔、以线代墨的江南刺绣技艺 苏绣发源于苏州吴"}

...（略）

event:sources
data:[{"type":"PROJECT","typeLabel":"非遗项目","id":1,"title":"苏绣","chunkId":272,"score":0.9},{"type":"ARTICLE","typeLabel":"资讯","id":1,"title":"苏绣入选国家级非遗代表性项目名录","chunkId":265,"score":0.139},{"type":"PRODUCT","typeLabel":"商品","id":1,"title":"苏绣·缠枝莲团扇","chunkId":270,"score":0.135}]

event:done
data:{"sessionId":17,"messageId":40,"tokens":147,"mode":"offline"}
```

事件字段：

| 事件 | data 字段 | 说明 |
|---|---|---|
| `meta` | `sessionId`、`messageId`、`mode`、`offline`、`note` | **首个事件**。`sessionId` 要立刻存下来，后续追问要带 |
| `delta` | `text` | 增量文本，直接追加到气泡 |
| `tool` | `name`、`status`（`running` / `done`） | 模型在调站内工具；可显示"正在查询站内项目…"，也可忽略 |
| `sources` | 数组，每项 `type`、`typeLabel`、`id`、`title`、`chunkId`、`score` | 引用来源，去重后最多 5 条；`id` 配合 `type` 可直接跳详情页 |
| `done` | `sessionId`、`messageId`、`tokens`、`mode` | 结束标记，前端据此收尾 |
| `error` | `code`、`message` | 生成中途失败。**此时 HTTP 已是 200**，必须在流内判断 |

回答正文里的 `[1] [2]` 与 `sources` 数组下标对应（第 n 条来源 = 第 n 个数组元素，从 1 开始）。

参数错误（未通过校验）不会进入流，直接返回普通 JSON：

```json
{ "code": 40001, "message": "请输入问题", "traceId": "b5141f007ae6" }
```

> 全局 `default-property-inclusion: non_null`，所以 `data` 为空时**整个字段不出现**，前端不要按 `data === null` 判断失败，一律看 `code`。

### 3.2 拍图识非遗

```http
POST {{baseUrl}}/api/ai/identify
Content-Type: multipart/form-data; boundary=----demo

------demo
Content-Disposition: form-data; name="file"; filename="demo.png"
Content-Type: image/png

< ./assets/demo.png
------demo--
```

限制：单文件 ≤2MB、`Content-Type` 必须是 `image/*`；游客每天 3 次（按 IP），登录用户每天 10 次。

成功响应（离线模式，识别降级）：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "sessionId": 18,
    "messageId": 42,
    "result": {
      "category": "未知",
      "name": "无法识别",
      "meaning": "当前未配置视觉模型，无法识别图片内容",
      "era": "未知",
      "confidence": 0.0,
      "tags": []
    },
    "related": { "projects": [], "inheritors": [], "products": [] },
    "degraded": true,
    "mode": "offline"
  },
  "traceId": "490c6ff930b6"
}
```

在线模式的 `related` 会长这样（用识别出的关键词回查站内，每组最多 3 条）：

```json
{
  "related": {
    "projects": [{ "id": 1, "title": "苏绣", "type": "PROJECT" }],
    "inheritors": [{ "id": 1, "title": "姚建萍", "type": "INHERITOR" }],
    "products": [{ "id": 1, "title": "苏绣·缠枝莲团扇", "type": "PRODUCT" }]
  },
  "degraded": false,
  "mode": "remote"
}
```

`degraded:true` 时 **`related` 一定是三个空数组**——识别失败时不去猜关联，避免推荐出与图片无关的条目。

非图片文件的失败响应：

```json
{ "code": 40001, "message": "只支持图片文件", "traceId": "6b0d1f22" }
```

限流响应（HTTP 429）：

```json
{ "code": 42901, "message": "今天的识别次数已用完（每日 3 次），请明天再试", "traceId": "7a2c9e10" }
```

### 3.3 我的会话分页

```http
GET {{baseUrl}}/api/ai/sessions?page=1&size=2
Authorization: Bearer {{userToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      { "id": 17, "title": "苏绣的工艺特点是什么？", "lastMessageAt": "2026-12-08T09:51:56+08:00", "createdAt": "2026-12-08T09:51:56+08:00" },
      { "id": 16, "title": "拍图识非遗", "lastMessageAt": "2026-12-08T09:51:49+08:00", "createdAt": "2026-12-08T09:51:49+08:00" }
    ],
    "total": 8,
    "page": 1,
    "size": 2
  },
  "traceId": "8c756aaefeb9"
}
```

### 3.4 会话消息分页

```http
GET {{baseUrl}}/api/ai/sessions/17/messages?page=1&size=20
Authorization: Bearer {{userToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      { "id": 39, "role": "USER", "content": "苏绣的工艺特点是什么？", "images": [], "sources": [], "createdAt": "2026-12-08T09:51:56+08:00" },
      { "id": 40, "role": "ASSISTANT", "content": "根据站内资料，可以这样理解：……", "images": [],
        "sources": [{ "id": 1, "type": "PROJECT", "score": 0.9, "title": "苏绣", "chunkId": 272, "typeLabel": "非遗项目" }],
        "createdAt": "2026-12-08T09:51:56+08:00" }
    ],
    "total": 2,
    "page": 1,
    "size": 20
  },
  "traceId": "6d364c9aebed"
}
```

`images` 与 `sources` 都是摘要/快照：图片只记"带过几张"，来源是**当时的**引用，不随内容更新变化。

### 3.5 删除会话 / 删除后查消息

```http
POST {{baseUrl}}/api/ai/sessions/17/delete
Authorization: Bearer {{userToken}}
```

```json
{ "code": 0, "message": "ok", "traceId": "1f8a0c7d" }
```

再查该会话的消息（HTTP 404）：

```json
{ "code": 40401, "message": "会话不存在", "traceId": "45b552dcb805" }
```

### 3.6 后台：切片分页

```http
GET {{baseUrl}}/admin/ai/chunks?page=1&size=1
Authorization: Bearer {{adminToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 272,
        "sourceType": "PROJECT",
        "sourceId": 1,
        "chunkIndex": 0,
        "title": "苏绣",
        "content": "《苏绣》以针代笔、以线代墨的江南刺绣技艺 苏绣发源于苏州吴县一带，以针法精细、色彩雅致著称，双面绣为其代表。",
        "createdAt": "2026-12-08T09:51:49+08:00"
      }
    ],
    "total": 2,
    "page": 1,
    "size": 1
  },
  "traceId": "cc808ad5a5b2"
}
```

不传 `sourceType` 默认按 `PROJECT` 过滤；**响应里没有 `embedding`**（1024 维数组对前端没有意义）。

### 3.7 后台：全量重建 / 单条重建

```http
POST {{baseUrl}}/admin/ai/reindex
Authorization: Bearer {{adminToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "PROJECT": { "sources": 5, "chunks": 2, "errors": 0 },
    "INHERITOR": { "sources": 4, "chunks": 4, "errors": 0 },
    "WORK": { "sources": 3, "chunks": 2, "errors": 0 },
    "ARTICLE": { "sources": 3, "chunks": 2, "errors": 0 },
    "ACTIVITY": { "sources": 4, "chunks": 2, "errors": 0 },
    "PRODUCT": { "sources": 8, "chunks": 4, "errors": 0 },
    "totalChunks": 16,
    "totalErrors": 0
  },
  "traceId": "c1591fb1de45"
}
```

```http
POST {{baseUrl}}/admin/ai/reindex/PROJECT/1
Authorization: Bearer {{adminToken}}
```

```json
{ "code": 0, "message": "ok", "data": { "type": "PROJECT", "id": 1, "chunks": 1 }, "traceId": "3bd8b37270d4" }
```

`sources` 是扫描到的来源条数，`chunks` 是实际写入切片数（草稿、未审核、已下架的内容会被清空，所以 `sources > chunks` 是正常现象）。

### 3.8 后台：知识库统计

```http
GET {{baseUrl}}/admin/ai/stats
Authorization: Bearer {{adminToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": { "PROJECT": 2, "INHERITOR": 4, "WORK": 2, "ARTICLE": 2, "ACTIVITY": 2, "PRODUCT": 4, "TOTAL": 16 },
  "traceId": "0cba0254ec18"
}
```

### 3.9 后台：会话分页

```http
GET {{baseUrl}}/admin/ai/sessions?page=1&size=3
Authorization: Bearer {{adminToken}}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      { "id": 17, "accountId": 3, "title": "苏绣的工艺特点是什么？", "messageCount": 2, "lastMessageAt": "2026-12-08T09:51:56+08:00", "createdAt": "2026-12-08T09:51:56+08:00" },
      { "id": 16, "accountId": 3, "title": "拍图识非遗", "messageCount": 2, "lastMessageAt": "2026-12-08T09:51:49+08:00", "createdAt": "2026-12-08T09:51:49+08:00" },
      { "id": 15, "title": "拍图识非遗", "messageCount": 2, "lastMessageAt": "2026-12-08T09:51:49+08:00", "createdAt": "2026-12-08T09:51:49+08:00" }
    ],
    "total": 14,
    "page": 1,
    "size": 3
  },
  "traceId": "c4f399f1c6b0"
}
```

游客会话**不返回 `accountId` 字段**（全局 `non_null`，为 null 的字段直接省略）——判断游客会话用 `!("accountId" in record)`，不要判 `accountId === null`。

## 4. 错误码

| code | HTTP | 触发条件 | 前端处理建议 |
|------|------|----------|--------------|
| 40101 | 401 | 未登录调用 `/api/ai/**`（`identify` 除外） | 跳登录，回到原页面 |
| 40301 | 403 | 普通用户调 `/admin/ai/**` | 不显示后台入口 |
| 40001 | 400 | 参数校验失败：问题为空 / 超 2000 字 / 图片超 3 张 / 非图片 / 超 2MB | 直接在对应输入框下提示 `message` |
| 40002 | 400 | 请求体不是合法 JSON、字段类型不符、路径参数不是数字 | 提示"请求格式有误"，检查前端拼参 |
| 40401 | 404 | 会话不存在，或不属于当前账号 | 刷新会话列表，回到新建会话 |
| 42901 | 429 | 拍图识别超每日额度（登录 10 次 / 游客 3 次） | 显示 `message`，禁用按钮到次日 |
| 50301 | 503 | 模型服务不可用（在线模式下上游超时/报错） | 提示稍后重试；流式场景体现在 `error` 事件里 |
| 50000 | 500 | 未预期异常 | 提示"服务器开小差了"，带 `traceId` 便于排障 |

## 5. 状态与规则

### 引用与可见性

- 切片入库时记快照，**检索返回前会按实时状态复核**：项目/资讯要`PUBLISHED`，传承人/作品/活动要审核通过，商品还要在售；
- 因此"内容下架"最多延迟到下一次检索，不会出现"引用了已下架项目"；
- 引用数量上限 5 条，同一来源多个切片只保留得分最高的一条。

### 重建时机

- 内容发布/下架/审核后，**不需要手动点重建**：定时任务每 60 秒扫描审计时间戳，自动重建变更过的来源；
- 全量重建只在换向量模型、改切块规则、或怀疑漏入库时用；
- 单条重建用于后台确认"某条内容到底切了几块"。

### 限流与配额

| 项 | 规则 |
|---|---|
| 拍图识别 · 登录 | 10 次 / 天 / 账号 |
| 拍图识别 · 游客 | 3 次 / 天 / IP |
| 对话 | 不限额（登录后可用） |
| 计数方式 | 单机内存、按东八区自然日；**重启清零、不跨实例** |

### 边界值

| 项 | 规则 |
|----|------|
| 问题长度 | 1–2000 字 |
| 每次携带图片 | ≤3 张（data URL） |
| 上传文件 | ≤2MB，`image/*` |
| 检索 topK | 默认 8（`app.ai.top-k`） |
| 工具轮数 | 最多 3 轮，最后一轮强制不带工具 |
| 历史上下文 | 最近 8 条消息（4 轮） |
| SSE 超时 | 120 秒 |
| 分页 | `size` 上限 100 |

## 6. 前端实现建议

### 对话页（SSE 接入）

- 用 `fetch` POST 而不是 `EventSource`：需要带 `Authorization` 与 JSON body，`EventSource` 两者都做不到；
- 逐行读 `response.body`（`TextDecoder` + 按 `\n\n` 切事件块），先读 `event:` 行再读 `data:` 行；
- 收到 `meta` 立刻记下 `sessionId`，本轮之后的追问都带上它；
- `delta` 追加到同一个气泡，不要每个 delta 新建一条消息；
- `done` 之后才把气泡标记为完成、启用"复制/重新生成"；`error` 时保留已生成内容并显示重试。

### 需要缓存的字典

- `sources[].typeLabel` 后端已给中文，不需要前端维护 `type → 中文` 映射；
- 引用点击跳转：按 `type` 拼详情页路径，`PROJECT→/projects/{id}`、`INHERITOR→/inheritors/{id}`、`WORK→/works/{id}`、`ARTICLE→/news/{id}`、`ACTIVITY→/activities/{id}`、`PRODUCT→/products/{id}`。

### 字段处理

- 后端已格式化、前端直接显示：`typeLabel`、`createdAt` / `lastMessageAt`（已带 `+08:00`）；
- 前端需要自己算：`confirm` 无；`confidence` 建议显示为百分比并附"AI 识别，仅供参考"；
- `mode === "offline"` 时在输入框上方显示"演示模式：未接入大模型，回答取自站内原文"。

### 交互分支

- 会话删除需二次确认，删除后清空右侧对话区；
- 拍图上传前在客户端先压到 2MB 以内（后端会拒），并限制 `image/*`；
- `degraded:true` 时不展示 `related` 区块，改提示"未识别出明确元素，可补充文字描述"；
- 限流 429 时禁用按钮并显示剩余额度文案，不要无限重试。

### 空态 / 加载态 / 错误态

- 空态：对话页建议给 3 条示例问题（"苏绣的工艺特点""昆曲为什么叫百戏之祖""最近有什么非遗活动"），点击即发送；
- 加载态：流式期间显示"正在检索站内资料…"，收到首个 `delta` 后改为光标闪烁；
- 错误态：`error` 事件与 HTTP 4xx/5xx 分开处理，前者保留半截回答，后者整轮失败。
