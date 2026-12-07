# 接口文档 · 师承与作品（lineage-work）

> 本文档由后端在模块完成时产出，示例响应均为真实运行结果（2026-12-07 实测）。
> 对应测试集：`server-api/http/04-lineage-work.http`
> 前端按本文档开发，字段以"响应示例"为准；文档与代码不一致时以文档为准并提 issue。

## 1. 模块职责

负责**传承人之间的关系**与**作品本身**：师承星图数据、作品增改删、图集与热点标注、作品审核。

不负责：传承人档案本身（见 `account`）、非遗项目（见 `heritage`）、账号与登录（见 `auth`）。

三条边界要说清：

- 师承关系**只能由管理员登记**，传承人只能查看自己的直接师承；
- 作品归属由登录态决定，接口不接收作者 ID；
- 前台任何作品接口**只返回 `PASSED`**，未通过审核的一律 404。

## 2. 接口清单

| 方法 | 路径 | 权限 | 说明 | 对应页面 |
|------|------|------|------|----------|
| GET | `/public/inheritors` | 公开 | 传承人分页（仅已通过） | 前台 · 传承人列表 |
| GET | `/public/inheritors/{id}` | 公开 | 传承人详情（项目+作品+一层师承） | 前台 · 传承人详情 |
| GET | `/public/inheritors/{id}/lineage` | 公开 | 师承星图（双向展开） | 前台 · 传承人详情「师承谱系」 |
| GET | `/public/works` | 公开 | 作品分页（仅已通过，代表作排前） | 前台 · 作品列表 / 项目详情 |
| GET | `/public/works/{id}` | 公开 | 作品详情（图集+热点，浏览量自增） | 前台 · 作品详情（放大镜） |
| GET | `/inheritor/lineage` | INHERITOR | 我的师承（直接师父/徒弟） | 工作台 · 我的师承 |
| GET | `/inheritor/works` | INHERITOR | 我的作品分页（含待审/驳回） | 工作台 · 作品管理 |
| GET | `/inheritor/works/{id}` | INHERITOR | 我的作品详情 | 工作台 · 作品编辑 |
| POST | `/inheritor/works` | INHERITOR | 新增作品（初始 PENDING） | 工作台 · 新增作品 |
| POST | `/inheritor/works/{id}` | INHERITOR | 修改作品（退回 PENDING） | 工作台 · 编辑作品 |
| POST | `/inheritor/works/{id}/delete` | INHERITOR | 删除作品 | 工作台 · 作品管理 |
| POST | `/inheritor/works/{id}/images/save` | INHERITOR | 整组保存图集 | 工作台 · 图集编辑 |
| POST | `/inheritor/works/{id}/hotspots/save` | INHERITOR | 整组保存热点 | 工作台 · 热点标注 |
| GET | `/admin/works` | ADMIN | 作品审核队列 | 后台 · 作品审核 |
| GET | `/admin/works/{id}` | ADMIN | 作品详情（审核用） | 后台 · 作品审核详情 |
| POST | `/admin/works/{id}/audit` | ADMIN | 审核作品 | 后台 · 作品审核 |
| GET | `/admin/lineage` | ADMIN | 师承关系分页 | 后台 · 师承管理 |
| POST | `/admin/lineage` | ADMIN | 登记师承关系（环检测） | 后台 · 师承管理 |
| POST | `/admin/lineage/{id}/delete` | ADMIN | 删除师承关系 | 后台 · 师承管理 |

## 3. 请求与响应示例

### 3.1 前台传承人列表

```http
GET {{baseUrl}}/public/inheritors?page=1&size=10&keyword=苏绣&fieldCode=EMBROIDERY
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 1,
        "realName": "陈守拙",
        "styleSchool": "苏绣·平针",
        "regionCode": "330100",
        "practiceYears": 40,
        "fieldCodes": ["EMBROIDERY"]
      }
    ],
    "total": 4,
    "page": 1,
    "size": 3
  },
  "traceId": "b1c0a9f4e2d3"
}
```

> `avatar` 为 null 时字段整体不返回（全局配置 `NON_NULL`），前端按"无头像"处理即可。

### 3.2 师承星图

```http
GET {{baseUrl}}/public/inheritors/1/lineage?depth=2
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "centerId": 1,
    "depth": 2,
    "nodes": [
      { "id": 1, "name": "陈守拙", "styleSchool": "苏绣·平针", "regionCode": "330100" },
      { "id": 3, "name": "沈青禾", "styleSchool": "苏绣·平针", "regionCode": "320500" },
      { "id": 4, "name": "林砚秋", "styleSchool": "苏绣·乱针", "regionCode": "320500" }
    ],
    "links": [
      { "source": 1, "target": 3, "startYear": 2012, "relationNote": "入室弟子，随师学平针十二年" },
      { "source": 1, "target": 4, "startYear": 2016, "relationNote": "后自辟乱针一路，与师姐风格分岔" }
    ],
    "masters": [],
    "apprentices": [
      { "id": 3, "name": "沈青禾", "styleSchool": "苏绣·平针", "regionCode": "320500" },
      { "id": 4, "name": "林砚秋", "styleSchool": "苏绣·乱针", "regionCode": "320500" }
    ]
  },
  "traceId": "0f3a7c21b8de"
}
```

失败响应（中心未通过审核或不存在）：

```json
{ "code": 40401, "message": "传承人不存在或尚未通过审核", "data": null, "traceId": "9c89029a5090" }
```

### 3.3 作品详情（含图集与热点）

```http
GET {{baseUrl}}/public/works/1
```

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "id": 1,
    "title": "双面绣·猫",
    "cover": "/files/demo/work-suxiu-cat.jpg",
    "summary": "同一块底料两面异色，正反皆可观",
    "description": "<p>双面绣要求针脚藏于两线之间，起落针不能露头。此件耗时十一个月。</p>",
    "representative": true,
    "auditStatus": "PASSED",
    "reviewedAt": "2026-12-07T17:25:43+08:00",
    "projectId": 1,
    "projectName": "苏绣",
    "inheritor": { "id": 1, "realName": "陈守拙", "styleSchool": "苏绣·平针" },
    "images": [
      { "id": 1, "url": "/files/demo/work-suxiu-cat-1.jpg", "caption": "正面·卧猫", "sortOrder": 0 },
      { "id": 2, "url": "/files/demo/work-suxiu-cat-2.jpg", "caption": "背面·异色猫", "sortOrder": 1 }
    ],
    "hotspots": [
      { "id": 1, "xPercent": 42.50, "yPercent": 38.00, "title": "猫眼·接针", "description": "瞳孔用接针层层压色，需在 0.5 毫米内换四种线", "sortOrder": 0 },
      { "id": 2, "xPercent": 68.00, "yPercent": 61.50, "title": "猫须·滚针", "description": "须线只用一根丝，滚针走出弧度后不再回针", "sortOrder": 1 }
    ],
    "viewCount": 2,
    "createdAt": "2026-12-07T17:25:43+08:00",
    "updatedAt": "2026-12-07T17:25:43+08:00"
  },
  "traceId": "5b7e1d9c4a02"
}
```

### 3.4 新增作品

```http
POST {{baseUrl}}/inheritor/works
Authorization: Bearer {{accessToken}}
Content-Type: application/json

{
  "title": "验证作品1765100000",
  "cover": "/files/demo/verify.jpg",
  "summary": "联调验证用",
  "representative": false
}
```

```json
{
  "code": 0,
  "message": "ok",
  "data": { "id": 4, "title": "验证作品1765100000", "auditStatus": "PENDING", "representative": false },
  "traceId": "3f7c1a2b9d10"
}
```

> `projectId` 可以不传（个人创作）。传了但不存在的项目 ID 返回 404。

### 3.5 整组保存热点

```http
POST {{baseUrl}}/inheritor/works/4/hotspots/save
Authorization: Bearer {{accessToken}}
Content-Type: application/json

{ "items": [ { "xPercent": 36.75, "yPercent": 52.50, "title": "验证热点", "description": "坐标按百分比保存" } ] }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": [ { "id": 3, "xPercent": 36.75, "yPercent": 52.5, "title": "验证热点", "description": "坐标按百分比保存", "sortOrder": 0 } ],
  "traceId": "7a1d3f8b0c44"
}
```

失败响应（坐标越界）：

```json
{ "code": 40001, "message": "热点横坐标不能大于 100", "data": null, "traceId": "e21b7c90d3aa" }
```

### 3.6 审核作品

```http
POST {{baseUrl}}/admin/works/4/audit
Authorization: Bearer {{accessToken}}
Content-Type: application/json

{ "auditStatus": "REJECTED" }
```

```json
{ "code": 40001, "message": "驳回时必须填写审核意见", "data": null, "traceId": "0a9c4e71b255" }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": { "id": 4, "auditStatus": "PASSED", "reviewedAt": "2026-12-07T17:40:12+08:00" },
  "traceId": "c4e81b0f7a96"
}
```

> `auditStatus = PENDING` 会被拒绝：审核只能给"通过"或"驳回"，把已通过的审回待审没有业务含义。

### 3.7 登记师承关系

```http
POST {{baseUrl}}/admin/lineage
Authorization: Bearer {{accessToken}}
Content-Type: application/json

{ "masterId": 3, "apprenticeId": 4, "startYear": 2019, "relationNote": "同门切磋，后结为师徒" }
```

```json
{
  "code": 0,
  "message": "ok",
  "data": { "id": 3, "masterId": 3, "masterName": "沈青禾", "apprenticeId": 4, "apprenticeName": "林砚秋", "startYear": 2019, "relationNote": "同门切磋，后结为师徒", "createdAt": "2026-12-07T17:27:53+08:00" },
  "traceId": "d5f42a25d859"
}
```

成环时的失败响应：

```json
{ "code": 40902, "message": "该关系会让师承形成环：林砚秋 已在 陈守拙 的师门之下", "data": null, "traceId": "74a0d7a3e6d4" }
```

## 4. 错误码

| code | HTTP | 触发条件 | 前端处理建议 |
|------|------|----------|--------------|
| 40001 | 400 | 参数校验失败：标题为空、热点坐标越界、驳回未填意见、审核结论为 PENDING | 直接展示 `message`（已指明哪个字段） |
| 40301 | 403 | 角色不足：普通用户访问 `/inheritor/**` 或 `/admin/**` | 不展示入口；命中时回首页 |
| 40302 | 403 | 操作他人作品 | 提示"只能操作自己的作品"，刷新列表 |
| 40401 | 404 | 作品/传承人不存在、未通过审核（含前台看草稿），或新增作品时 `projectId` 无效 | 详情页按"内容不存在或未通过审核"处理；表单场景提示重新选择项目 |
| 40901 | 409 | 档案未通过审核就想发作品 | 引导去"完善档案"，不报程序错误 |
| 40902 | 409 | 师承关系成环 | 提示具体是谁在谁的师门之下 |
| 40905 | 409 | 师承关系重复登记 | 提示"已存在"，刷新关系列表 |

## 5. 状态与规则

### 状态机

```
新增/改稿 ──► PENDING ──通过──► PASSED ──改稿──► PENDING
                  └──驳回──► REJECTED ──改稿──► PENDING
```

- 前台只读 `PASSED`；作者与管理员能看全部；
- **改稿一律回 `PENDING` 且清空上一轮审核意见**，与传承人档案保持一致；
- 改稿不重置浏览量。

### 归属与权限

- 作品的写接口不接受作者 ID，作者取自登录态；服务层再比对 `inheritorId`；
- 越权返回 `403 / 40302`；稿件不存在返回 `404 / 40401`（先查存在再比归属，避免泄漏他人作品 ID 是否有效）。

### 师承规则

| 规则 | 说明 |
|------|------|
| 自环 | 师父 = 徒弟 → `40001` |
| 重复 | 同一对已登记 → `40905` |
| 成环 | 徒弟已是师父的祖先 → `40902`（递归查询判定，非穷举） |
| 双方资格 | 两人都必须 `PASSED`，否则 `40401` |
| 星图范围 | 双向各展开 `depth` 层，默认 2、上限 4；只含 `PASSED` 节点 |

### 边界值

| 项 | 规则 |
|----|------|
| 分页 | `size` 上限 100，超出静默截断并记 warn |
| 标题 | 1–100 字 |
| 热点坐标 | `0 ≤ xPercent,yPercent ≤ 100`，两位小数 |
| 图集/热点 | 整组替换，传空数组即清空 |
| 代表作 | 同一作者只有一件，设新的会自动取消旧的 |

## 6. 前端实现建议

### 星图（ECharts graph）

`nodes` / `links` 可直接映射为 `series[0].data` 与 `series[0].links`，字段名 `id/name/source/target` 与 ECharts 约定一致，无需中间层。三点建议：

1. `links` 用箭头（`edgeSymbol: ['none','arrow']`）表达"师父 → 徒弟"，并在 `label.formatter` 里显示 `startYear`；
2. 中心节点用 `centerId` 判定并放大，点击节点时用它的 `id` 重新请求该接口实现"换中心"；
3. `depth` 到 4 时提示"已展开全部"，避免用户反复点击无反馈。

### 热点放大镜

- 容器 `position: relative`，热点用 `left: {{xPercent}}%; top: {{yPercent}}%` + `transform: translate(-50%, -50%)`；
- 放大镜用 `background-size: 200%` + `background-position` 计算，不要用 CSS `zoom`（会触发重排且不跟随鼠标）；
- 热点与侧栏列表用 `sortOrder` 同序，点列表项时高亮对应圆点。

### 列表与搜索

- 传承人列表：`fieldCode` 做标签筛选，`keyword` 做姓名/流派搜索，建议 300ms 防抖；
- 作品列表：按 `inheritorId` 或 `projectId` 取，代表作已在服务端排前，前端不要再排序；
- 工作台列表按 `auditStatus` 分 tab（全部 / 待审 / 已通过 / 已驳回）。

### 字段处理

- 后端已格式化：`createdAt` / `reviewedAt` 均为 `+08:00` 的 ISO 字符串，直接展示或本地化；
- 前端需自己算：无（星级、百分比都由后端给数值）；
- `auditStatus` 中文映射：`PENDING 待审核 / PASSED 已通过 / REJECTED 已驳回`。

### 交互分支

- 审核驳回必须填意见，前端先做非空校验，避免一次无谓请求；
- 改稿会退回待审，提交前提示"修改后将重新进入审核队列"；
- 删除作品需二次确认，删除后回到列表并移除该项；
- 热点标注建议先本地拖拽预览，点"保存"才提交整组。

### 空态 / 加载态 / 错误态

- 无师承时星图区展示"暂未登记师承关系"，而不是空白画布；
- 无作品时展示"还没有作品"+ 新增按钮（仅作者自己可见）；
- 40302 不要弹"系统错误"，明确提示归属问题；
- 40401 在详情页统一按"内容不存在或未通过审核"处理。
