# 03 · API 与错误码

## 1. URL 与方法

| 前缀 | 使用者 | 鉴权 |
|------|--------|------|
| `/auth/**` | 所有人 | 除 refresh/logout 外公开 |
| `/public/**` | 游客 | 公开 |
| `/api/**` | 登录用户 | 需登录（`/api/ai/identify` 例外） |
| `/inheritor/**` | 传承人、管理员 | `ROLE_INHERITOR` / `ROLE_ADMIN` |
| `/admin/**` | 管理员 | `ROLE_ADMIN` |
| `/files/**` | 所有人 | 公开静态资源 |

方法只用 **GET / POST**：

- 查询、详情、列表 → `GET`；
- 新增、修改、删除、状态变更 → `POST`；
- 删除 → `POST /{id}/delete`；
- 批量覆盖保存（时间轴、热点）→ `POST /{id}/xxx/save`；
- 不用 PUT / PATCH / DELETE。

资源名用复数、短横线：`/admin/heritage-projects`、`/api/ai/sessions`。

## 2. 统一响应

```java
public record Result<T>(int code, String message, T data, String traceId) {
    public static <T> Result<T> ok(T data) {
        return new Result<>(0, "ok", data, TraceIdHolder.get());
    }
    public static <T> Result<T> fail(ErrorCode code) {
        return new Result<>(code.getCode(), code.getMessage(), null, TraceIdHolder.get());
    }
}
```

```json
{ "code": 0, "message": "ok", "data": {}, "traceId": "3f7c1a..." }
```

`code = 0` 表示成功。失败时 `data` 为 `null`，`message` 必须是人能看懂的中文。

## 3. HTTP 状态码

**HTTP 状态码必须真实**，不再全部返回 200。

| 场景 | HTTP | code |
|------|------|------|
| 成功 | 200 | 0 |
| 参数校验失败 | 400 | 40001 |
| 未登录 / token 无效 | 401 | 40101 |
| token 过期 | 401 | 40102 |
| 账号被禁用 | 401 | 40103 |
| 无权限 | 403 | 40301 |
| 操作他人资源 | 403 | 40302 |
| 资源不存在 | 404 | 40401 |
| 状态冲突 | 409 | 40901 |
| 关系成环 | 409 | 40902 |
| 库存不足 | 409 | 40903 |
| 重复报名 | 409 | 40904 |
| 限流 | 429 | 42901 |
| 外部服务不可用（LLM/Embedding） | 503 | 50301 |
| 未知异常 | 500 | 50000 |

`GlobalExceptionHandler` 用 `@ResponseStatus` 或 `ResponseEntity` 设置真实状态码；Spring Security 的 401/403 由 `RestAuthEntryPoint` / `RestAccessDeniedHandler` 输出同样结构。

## 4. 分页

入参：`page`（从 1 起，默认 1）、`size`（默认 10，**上限 100**）、`sort`（白名单字段，默认 `id,desc`）。

出参：

```java
public record PageResult<T>(List<T> records, long total, int page, int size) {
    public static <T> PageResult<T> of(Page<T> page) {
        return new PageResult<>(page.getContent(), page.getTotalElements(),
                page.getNumber() + 1, page.getSize());
    }
}
```

`size > 100` 时截断为 100 并在日志里 warn，不报错。`sort` 只允许实体已有字段，防止注入不存在列。

## 5. 参数校验

- DTO 用 Jakarta Validation，message 写中文；
- Controller 参数加 `@Valid`；
- 分组校验用 `@Validated` + 分组接口，不写手工 if；
- 业务规则校验（状态是否允许、归属是否正确）放 Service，不放注解。

```java
public record ProjectCreateDTO(
        @NotBlank(message = "项目名称不能为空") @Size(max = 50) String name,
        @NotNull(message = "分类不能为空") Long categoryId,
        @NotNull(message = "级别不能为空") ProjectLevel level) {
}
```

## 6. 时间与金额

- 时间出参：`2026-12-07T10:00:00+08:00`；
- 时间入参：接受 `+08:00` 或 `Z`；
- 金额出参：`268.00`（JSON number，两位小数），不使用字符串。

## 7. 文件

- 上传：`multipart/form-data`，字段名 `file`；批量最多 9 个；
- 单文件 ≤ 20MB；类型白名单 jpg/jpeg/png/webp/gif/mp4/mp3/pdf；
- 返回相对路径 `/files/{module}/{type}/{yyyyMMdd}/{uuid}.ext`；
- 前端拼域名，后端不返回绝对地址。

## 8. SSE

`POST /api/ai/chat` 返回 `text/event-stream`，事件名固定：

```
meta / tool / delta / sources / done / error
```

前端用 `fetch` + `ReadableStream` 解析；服务端 120s 超时，`onCompletion/onTimeout/onError` 都必须落库。

## 9. OpenAPI 注解

- `springdoc-openapi-starter-webmvc-ui`，只在 `dev` profile 开启 UI，生产关闭；
- 每个 Controller 加 `@Tag(name = "中文模块名")`，**tag 名与模块文档一一对应**，Apifox 导入后就是按模块分组；
- 每个方法加 `@Operation(summary = "中文，动词开头")` 与 `@Operation(description = ...)`（一句话说清业务规则）；
- DTO/VO 字段加 `@Schema(description = "中文", example = "真实值")`；`example` 必须能直接跑通；
- 全局 `SecurityScheme` 声明 `bearerAuth`，受保护接口标 `@SecurityRequirement(name = "bearerAuth")`；
- 构建时导出到 `docs/api/openapi.yaml`。**不用 springdoc 的 maven 插件**——它要求构建期间有服务在跑，CI 和本地都容易挂；改为一个测试类在随机端口启动应用后抓取并落盘：

```java
@SpringBootTest(webEnvironment = RANDOM_PORT)
class OpenApiExportTest {

    @LocalServerPort int port;

    @Test
    void exportOpenApiYaml() throws Exception {
        String yaml = RestClient.create()
                .get().uri("http://localhost:" + port + "/v3/api-docs.yaml")
                .retrieve().body(String.class);
        Files.writeString(Path.of("../docs/api/openapi.yaml"), yaml);
    }
}
```

`./mvnw test -Dtest=OpenApiExportTest` 即刷新文档；这份测试也顺带保证"应用能启动、注解没写坏"。

`openapi.yaml` 是**生成物**：可以入库（方便 Gemini 和 Apifox 直接取用），但禁止手工编辑，改接口只能改注解后重新导出。

## 10. 模块接口文档（给前端的主要交付物）

一模块一篇：`docs/api/接口文档-<module>.md`。`<module>` 用包名短名：`auth`、`account`、`heritage`、`inheritor`、`work`、`mall`、`content`、`interaction`、`ai`、`admin`。

固定六节，缺一节不算交付：

### 10.1 模块职责

一段话说明这个模块管什么、边界在哪（例如"只管商品资料与上下架，不碰订单"）。

### 10.2 接口清单表

| 方法 | 路径 | 权限 | 说明 | 对应页面 |
|------|------|------|------|----------|
| GET | `/public/heritage-projects` | 公开 | 项目分页列表 | 前台-项目列表 |
| POST | `/admin/heritage-projects` | ADMIN | 新增项目 | 后台-项目管理 |

"对应页面"一栏必须填，前端靠这列判断谁该调哪个接口。

### 10.3 请求/响应示例

```http
POST /auth/login
Content-Type: application/json

{ "username": "admin", "password": "Admin@123456" }
```

```json
{ "code": 0, "message": "ok", "data": { "accessToken": "eyJ...", "role": "ADMIN" }, "traceId": "3f7c1a" }
```

**示例响应必须是真实跑出来的**，ID 用种子数据里的值。禁止手写想象值——前端会照着它写死字段。

### 10.4 错误码

只列本模块会用到的，写清触发条件：

| code | HTTP | 触发条件 |
|------|------|----------|
| 40901 | 409 | 项目已下架，不能重复提交审核 |

### 10.5 状态与规则

- 状态机：列出枚举值与合法迁移（`PENDING → APPROVED / REJECTED`）；
- 归属校验：哪些接口只能操作自己的资源；
- 边界值：分页上限、金额范围、时间窗、名额。

### 10.6 前端实现建议

写给 Gemini 的落地提示，**只管数据与交互，不管视觉**：

- 哪些接口返回字典需要缓存（分类、级别、状态枚举）；
- 列表用哪种分页（页码 / 滚动加载）、是否需要防抖搜索；
- 哪些字段后端已格式化、哪些要前端算（例如 `statusLabel` 后端给，金额前端只显示）；
- 有哪些空态、加载态、错误态要处理；
- 该模块有哪些交互分支（例如"审核驳回必须填意见"）。

### 10.7 收尾篇（全量交付时补）

模块文档写完后，另补两篇跨模块的，前端靠这两篇决定"先做哪页、怎么跑起来"：

- `docs/api/00-页面与接口映射.md`：页面清单 → 每页要调的接口、字段用途、进入条件；按前端实现顺序排列，不按后端模块顺序。
- `docs/api/01-启动与联调.md`：起库与起服务的命令、种子账号、静态资源路径、跨域与代理配置、常见 4xx 的排查表。

## 11. 接口变更规则

后端先行、前端后接，所以变更成本低，但仍要留痕：

| 变更 | 是否允许 | 做法 |
|------|----------|------|
| 新增可选字段 | 允许 | 直接加，前端忽略即可 |
| 新增必填字段 | 允许 | 同时给默认值，文档标注"必填但兼容旧调用" |
| 改字段名/语义 | 避免 | 若必须改，同批更新文档并在交付记录写 `BREAKING` |
| 删字段 / 改 URL | 避免 | 后端未交付前端前可自由改；一旦文档发给 Gemini，按 `BREAKING` 记录 |
| 改业务规则 | 允许 | 更新文档 §10.5，并说明对已实现页面的影响 |

每次模块交付时，在交付记录里写一行"接口变更"：新增 N 个、修改 M 个、删除 K 个；有 `BREAKING` 必须单独标红。
