# 接口文档 · 非遗内容（heritage）

> 示例响应均为本地实跑结果（2026-12-07，`http://localhost:7245`）。
> 对应测试集：`server-api/http/03-heritage.http`
> 覆盖：门类、非遗项目（前台浏览 + 后台维护）、传承人入驻审核。

## 1. 模块职责

- **门类**：非遗分类字典，前台当筛选条件，后台可排序、停用；
- **项目**：非遗项目主数据，含级别、地区、封面、摘要、正文、起源地坐标、媒体、关联传承人；
- **审核**：管理员对传承人入驻档案给出 `PASSED` / `REJECTED`。

不负责：作品、活动、资讯（后续模块）、项目时间轴与师承关系（特色模块）。

## 2. 接口清单

### 公开（游客可访问）

| 方法 | 路径 | 说明 | 对应页面 |
|------|------|------|----------|
| GET | `/public/categories` | 启用中的门类，前台筛选字典 | 前台-首页/列表页筛选 |
| GET | `/public/heritage-projects` | 项目分页，仅已发布 | 前台-项目列表、搜索结果 |
| GET | `/public/heritage-projects/{id}` | 项目详情，累加浏览量 | 前台-项目详情 |
| GET | `/public/heritage-projects/{id}/timeline` | 项目时空卡：起源地 + 时间轴节点 | 前台-项目详情「时空」模块 |

### 后台 · 门类

| 方法 | 路径 | 说明 | 对应页面 |
|------|------|------|----------|
| GET | `/admin/categories` | 全部门类（含停用），按排序值升序 | 后台-门类管理 |
| POST | `/admin/categories` | 新增 | 后台-门类管理 |
| POST | `/admin/categories/{id}` | 修改 | 后台-门类管理 |
| POST | `/admin/categories/{id}/status` | 启用 / 停用 | 后台-门类管理 |
| POST | `/admin/categories/{id}/delete` | 删除（有项目时拒绝） | 后台-门类管理 |

### 后台 · 项目

| 方法 | 路径 | 说明 | 对应页面 |
|------|------|------|----------|
| GET | `/admin/heritage-projects` | 分页，含草稿与下架 | 后台-项目管理 |
| GET | `/admin/heritage-projects/{id}` | 详情（编辑用） | 后台-项目编辑 |
| POST | `/admin/heritage-projects` | 新增，初始 `DRAFT` | 后台-项目编辑 |
| POST | `/admin/heritage-projects/{id}` | 修改 | 后台-项目编辑 |
| POST | `/admin/heritage-projects/{id}/status` | 发布 / 下架 | 后台-项目管理 |
| POST | `/admin/heritage-projects/{id}/delete` | 删除（级联清媒体与关联） | 后台-项目管理 |
| GET | `/admin/heritage-projects/{id}/timeline` | 时空卡（草稿也可读） | 后台-项目编辑「时间轴」页签 |
| POST | `/admin/heritage-projects/{id}/timeline/save` | 整组保存时间轴（先删后插） | 后台-项目编辑「时间轴」页签 |
| POST | `/admin/heritage-projects/{id}/media/save` | 整组保存媒体 | 后台-项目编辑-媒体 |
| POST | `/admin/heritage-projects/{id}/inheritors/save` | 整组保存关联传承人 | 后台-项目编辑-传承人 |

### 后台 · 传承人审核

| 方法 | 路径 | 说明 | 对应页面 |
|------|------|------|----------|
| GET | `/admin/inheritors` | 档案分页，可按审核状态筛选 | 后台-传承人审核 |
| POST | `/admin/inheritors/{id}/audit` | 通过 / 驳回 | 后台-传承人审核 |

## 3. 请求与响应示例

### 3.1 门类列表（公开）

```http
GET /public/categories
```

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    { "id": 1, "name": "传统技艺", "icon": "craft", "sortOrder": 10, "status": "ENABLED", "description": "刺绣、陶瓷、木作等手工技艺" },
    { "id": 2, "name": "传统音乐", "icon": "music", "sortOrder": 20, "status": "ENABLED", "description": "昆曲、古琴、民歌等" },
    { "id": 3, "name": "传统美术", "icon": "art", "sortOrder": 30, "status": "ENABLED", "description": "年画、剪纸、泥塑等" },
    { "id": 4, "name": "民俗", "icon": "folk", "sortOrder": 40, "status": "ENABLED", "description": "节庆、礼仪、传统体育" }
  ],
  "traceId": "8076e5831250"
}
```

### 3.2 项目列表（公开）

```http
GET /public/heritage-projects?page=1&size=10&level=NATIONAL&keyword=%E8%8B%8F%E7%BB%A3
```

> **中文关键字必须 URL 编码**。Tomcat 在连接器层就拒绝查询串里的原始非 ASCII 字节，会返回 400 HTML；浏览器、axios、fetch 默认都会编码，手工 curl 时要注意。

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 1,
        "name": "苏绣",
        "cover": "/files/demo/suxiu-cover.jpg",
        "summary": "以针代笔、以线代墨的江南刺绣技艺",
        "level": "NATIONAL",
        "levelLabel": "国家级",
        "categoryId": 1,
        "categoryName": "传统技艺",
        "regionCode": "320500",
        "viewCount": 2,
        "publishStatus": "PUBLISHED",
        "createdAt": "2026-12-07T17:12:15+08:00"
      }
    ],
    "total": 1,
    "page": 1,
    "size": 10
  },
  "traceId": "bd1eb36e61e5"
}
```

### 3.3 项目详情（公开）

```http
GET /public/heritage-projects/1
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "name": "苏绣",
    "categoryId": 1,
    "categoryName": "传统技艺",
    "level": "NATIONAL",
    "levelLabel": "国家级",
    "regionCode": "320500",
    "cover": "/files/demo/suxiu-cover.jpg",
    "summary": "以针代笔、以线代墨的江南刺绣技艺",
    "content": "<p>苏绣发源于苏州吴县一带……</p>",
    "viewCount": 2,
    "publishStatus": "PUBLISHED",
    "originLng": 120.585300,
    "originLat": 31.298900,
    "originEra": "宋代",
    "media": [
      { "mediaType": "IMAGE", "url": "/files/demo/suxiu-1.jpg", "title": "双面绣·猫", "sortOrder": 0 },
      { "mediaType": "IMAGE", "url": "/files/demo/suxiu-2.jpg", "title": "平针绣·荷花", "sortOrder": 1 }
    ],
    "inheritors": [
      { "id": 1, "realName": "陈守拙", "styleSchool": "苏绣·平针", "avatar": null }
    ],
    "createdAt": "2026-12-07T17:12:15+08:00",
    "updatedAt": "2026-12-07T17:12:15+08:00"
  },
  "traceId": "0e1a..."
}
```

草稿或不存在（HTTP 404，两者返回同一句，不确认存在性）：

```json
{ "code": 40401, "message": "项目不存在或未发布", "traceId": "7cda0f6bc7d9" }
```

### 3.4 新增项目（后台）

```http
POST /admin/heritage-projects
Authorization: Bearer <adminToken>
Content-Type: application/json

{
  "categoryId": 3,
  "name": "测试纸马",
  "level": "COUNTY",
  "summary": "集成验证",
  "cover": "/files/demo/test.jpg"
}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 4, "name": "测试纸马", "categoryId": 3, "categoryName": "传统美术",
    "level": "COUNTY", "levelLabel": "县级", "cover": "/files/demo/test.jpg",
    "summary": "集成验证", "viewCount": 0, "publishStatus": "DRAFT",
    "media": [], "inheritors": [],
    "createdAt": "2026-12-07T17:12:25+08:00", "updatedAt": "2026-12-07T17:12:25+08:00"
  },
  "traceId": "2d12f76c0665"
}
```

### 3.5 发布（缺封面时拒绝）

```http
POST /admin/heritage-projects/5/status
Authorization: Bearer <adminToken>
Content-Type: application/json

{ "publishStatus": "PUBLISHED" }
```

```json
{ "code": 40901, "message": "发布前请先填写封面与摘要", "traceId": "61f9d9920b5e" }
```

### 3.6 保存媒体（整组替换）

```http
POST /admin/heritage-projects/1/media/save
Authorization: Bearer <adminToken>
Content-Type: application/json

{
  "items": [
    { "mediaType": "IMAGE", "url": "/files/demo/suxiu-1.jpg", "title": "双面绣·猫", "sortOrder": 0 },
    { "mediaType": "VIDEO", "url": "/files/demo/suxiu.mp4", "title": "针法演示", "sortOrder": 1 }
  ]
}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": [
    { "mediaType": "IMAGE", "url": "/files/demo/suxiu-1.jpg", "title": "双面绣·猫", "sortOrder": 0 },
    { "mediaType": "VIDEO", "url": "/files/demo/suxiu.mp4", "title": "针法演示", "sortOrder": 1 }
  ],
  "traceId": "eb043878be0e"
}
```

传 `{"items": []}` 即清空。

### 3.7 保存关联传承人

```http
POST /admin/heritage-projects/1/inheritors/save
Authorization: Bearer <adminToken>
Content-Type: application/json

{ "inheritorIds": [1] }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": [{ "id": 1, "realName": "陈守拙", "styleSchool": "苏绣·平针" }],
  "traceId": "9db2c6e1b843"
}
```

> 传的是**传承人档案 ID**，不是账号 ID。两者是不同序列，传错不会报错，只会显示成别人的名字。

### 3.8 删除门类（有项目时拒绝）

```http
POST /admin/categories/1/delete
Authorization: Bearer <adminToken>
```

```json
{ "code": 40901, "message": "该门类下还有 2 个项目，请先转移或删除项目", "traceId": "54f2571c9e14" }
```

### 3.9 传承人审核队列

```http
GET /admin/inheritors?auditStatus=PENDING&page=1&size=5
Authorization: Bearer <adminToken>
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 2, "accountId": 5, "username": "li33812", "realName": "李慕白",
        "gender": "MALE", "birthDate": "1972-09-08", "regionCode": "330100",
        "practiceYears": 30, "bio": "少年随师学艺",
        "auditStatus": "PENDING",
        "createdAt": "2026-12-07T16:56:53+08:00"
      }
    ],
    "total": 1, "page": 1, "size": 5
  },
  "traceId": "0bbb85cd03cc"
}
```

### 3.10 审核

```http
POST /admin/inheritors/2/audit
Authorization: Bearer <adminToken>
Content-Type: application/json

{ "auditStatus": "REJECTED" }
```

驳回不填意见（HTTP 400）：

```json
{ "code": 40001, "message": "驳回时必须填写审核意见", "traceId": "4357822fc348" }
```

```http
POST /admin/inheritors/2/audit
Authorization: Bearer <adminToken>
Content-Type: application/json

{ "auditStatus": "PASSED" }
```

```json
{ "code": 0, "message": "ok", "traceId": "045542dd9687" }
```

### 3.11 项目时空卡（公开）

```http
GET {{baseUrl}}/public/heritage-projects/1/timeline
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "origin": { "regionCode": "320500", "lng": 120.5853, "lat": 31.2989, "era": "宋代" },
    "events": [
      {
        "id": 1, "era": "宋代", "yearLabel": "约 1086 年", "title": "双面绣雏形出现",
        "description": "苏州吴县一带出现双面绣，正反两面纹样相同、针脚不露，是苏绣区别于其它绣种的关键技法。",
        "lng": 120.5853, "lat": 31.2989,
        "imageUrl": "/files/demo/timeline-suxiu-1.jpg", "sortOrder": 0
      },
      {
        "id": 4, "era": "当代", "yearLabel": "2006 年", "title": "列入国家级非遗名录",
        "description": "苏绣列入第一批国家级非物质文化遗产代表性项目名录，苏州刺绣研究所为申报单位。",
        "lng": 120.5853, "lat": 31.2989,
        "imageUrl": "/files/demo/timeline-suxiu-4.jpg", "sortOrder": 3
      }
    ]
  },
  "traceId": "4dbedb0a20fa"
}
```

- 未发布（草稿/下架）与不存在都返回 **404 / 40401**，不区分"存在但不可见"；
- 项目没有节点时 `events` 是**空数组**（不是 404），前端据此隐藏整块「时空」；
- 节点 `lng/lat` 可能为 `null`，表示该节点就在起源地，请回落到 `origin.lng/lat`；
- 坐标系统一 **GCJ-02**（与腾讯地图、ECharts 中国地图一致），不要换成 WGS-84 或 BD-09；
- `origin` **可能整个字段不存在**：项目还没填起源地时（草稿录入中）后端不返回空对象，避免前端把地图中心错误地定到 (0,0)。所以判断顺序是：先看 `events` 有没有内容，再看 `origin` 在不在。

### 3.12 整组保存时间轴（后台）

```http
POST {{baseUrl}}/admin/heritage-projects/{id}/timeline/save
Authorization: Bearer {{adminToken}}
Content-Type: application/json

{
  "items": [
    { "era": "宋代", "yearLabel": "约 1086 年", "title": "起源节点",
      "description": "……", "lng": 120.5853, "lat": 31.2989, "sortOrder": 0 },
    { "era": "当代", "yearLabel": "2006 年", "title": "入名录节点",
      "imageUrl": "/files/demo/timeline-2.jpg", "sortOrder": 1 }
  ]
}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "origin": { "regionCode": "320500", "lng": 120.5853, "lat": 31.2989, "era": "宋代" },
    "events": [
      {
        "id": 41, "era": "宋代", "yearLabel": "约 1086 年", "title": "起源节点",
        "description": "文档示例", "lng": 120.5853, "lat": 31.2989, "sortOrder": 0
      },
      {
        "id": 42, "era": "当代", "yearLabel": "2006 年", "title": "入名录节点",
        "imageUrl": "/files/demo/timeline-2.jpg", "sortOrder": 1
      }
    ]
  },
  "traceId": "66534c46f1df"
}
```

- **整组覆盖**：服务端先删该项目的全部节点再插入，传空数组等于清空；
- 返回保存后的完整时间轴，前端不必再 GET 一次；
- `sortOrder` 不传则按提交顺序自动编号（第 n 条 = n−1），不要把所有节点都填 0；
- 单次最多 30 个节点；`era`、`title` 必填，`description` ≤1000 字，坐标可空；
- **示例别直接对着苏绣（id=1）跑**：整组覆盖会把种子节点删掉。先在后台新建一个项目，拿到它自己的 ID 再保存。

## 4. 错误码

| code | HTTP | 触发条件 | 前端处理建议 |
|------|------|----------|--------------|
| 40001 | 400 | 审核结论为 PENDING；驳回未填意见；字段校验失败 | 定位到对应字段展示 |
| 40301 | 403 | 非管理员访问 `/admin/**` | 按角色隐藏入口 |
| 40401 | 404 | 项目/门类/档案不存在；项目未发布 | 前台给"内容不存在或已下架"页 |
| 40901 | 409 | 门类下还有项目不能删；发布缺封面或摘要 | 展示 `message`，引导去补全 |
| 40905 | 409 | 门类名称重复 | 提示换名 |

## 5. 状态与规则

### 项目发布状态

```
DRAFT ──发布──► PUBLISHED ──下架──► OFFLINE
  ▲                                    │
  └──────────────重新发布──────────────┘
```

- 只有 `PUBLISHED` 出现在前台；`DRAFT` 与 `OFFLINE` 对访客都是 404；
- **发布前必须有封面与摘要**，否则 409（列表页要靠它们渲染卡片）；
- 新建项目默认 `DRAFT`，上下架是独立接口，不混在编辑表单里。

### 门类

- 停用（`DISABLED`）只影响前台筛选列表，已有项目仍可正常访问；
- 删除前校验：门类下有任何项目就拒绝，避免项目详情页显示"未分类"。

### 传承人审核

```
PENDING ──通过──► PASSED
   └────驳回（必须填意见）──► REJECTED ──本人修改档案──► PENDING
```

- 审核不改账号角色：入驻时角色已是 `INHERITOR`，区别只在档案状态；
- 前台项目详情里的 `inheritors` 只包含 `PASSED` 的档案；
- 已通过的档案被本人修改会自动退回 `PENDING`（见 `接口文档-account.md` §5）。

### 时空卡

- 节点属于项目，随项目**级联删除**；前台只在项目 `PUBLISHED` 时可见；
- 没有节点不代表出错：`events: []` 是正常状态，前端隐藏整块而不是显示空地图；
- 坐标统一 GCJ-02，节点坐标为空表示"就在起源地"，**不要**在后端或前端把它 default 成 0,0（会把点打到几内亚湾）；
- 后台编辑是整组提交：一次保存覆盖全部节点，没有单条增删接口。

### 归属与权限

- 公开接口无任何写操作；
- 后台接口全部 `@PreAuthorize("hasRole('ADMIN')")`，与 URL 规则形成双保险。

## 6. 前端实现建议

### 6.1 列表页

- 筛选条件（门类、级别、关键字）建议同步到 URL query，便于分享与回退；
- 关键字输入 300ms 防抖，**必须 encodeURIComponent**；
- `levelLabel` / `categoryName` 后端已给，不要在前端再维护一份枚举中文；
- 卡片至少展示：封面、名称、`levelLabel`、`categoryName`、`summary` 截断两行。

### 6.2 详情页

- `content` 是富文本 HTML，用 `v-html` 渲染前建议过一遍白名单（防止编辑端无意粘贴脚本）；
- `media` 按 `mediaType` 分渲染：`IMAGE` 走图集灯箱，`VIDEO` 用 `<video controls>`，`AUDIO` 用 `<audio>`；
- `inheritors` 可能为空数组，空态写"暂未关联传承人"，不要留空白块；
- `originLng` / `originLat` 是 **GCJ-02**，直接喂腾讯地图，不要再做坐标系转换。

### 6.2.1 时空卡（项目详情页）

- 模块位置：详情页顶部、正文之前；`events.length === 0` 时整块不渲染；
- 地图用 ECharts `geo` + `scatter`，`origin` 打一个点，节点各打一个点；坐标系按 GCJ-02；
- 时间轴刻度优先用 `era` 分组（宋 / 明 / 近代 / 当代），`yearLabel` 只作副标题——它允许"约""前后"这类模糊表述，不能当数值排序；
- 点节点时 `dispatchAction({ type: 'geoRoam' })` 飞向该坐标，右侧滑出事件卡（`imageUrl` + `description`）；
- 节点 `lng/lat` 为空时用 `origin.lng/lat`，不要跳过这个节点；
- 图片用固定比例容器 + lazy 加载，避免地图渲染完成时因图片撑开而抖动。

### 6.3 后台项目编辑

- 保存与发布分开：编辑页只调 `POST /admin/heritage-projects/{id}`，发布按钮单独调 `/status`；
- 媒体与传承人各自有独立保存按钮，改动后必须分别提交，**不要以为保存项目就把它们带上了**；
- 传承人选择器里显示"姓名（流派）"，提交的是 `id`（档案 ID）；
- 删除项目要二次确认，并提示"媒体与关联关系会一并删除"。

### 6.4 审核页

- 默认进入时筛 `auditStatus=PENDING`，按提交时间正序（等得最久的排最前）；
- 驳回弹窗里意见是必填，前端先校验一次，避免白跑一次 400；
- 列表要显示 `username`：同名同姓时靠它区分是谁提交的；
- 审核通过后该传承人才会出现在项目详情的关联列表里，可提示管理员"已可在前台看到"。

### 6.5 空态

- 项目列表无结果："没有找到相关项目，试试换个关键词或门类"；
- 审核队列为空："暂无待审核的入驻申请"。
