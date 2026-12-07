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

## 9. OpenAPI

- `springdoc-openapi-starter-webmvc-ui`，只在 `dev` profile 开启 UI；
- 每个 Controller 加 `@Tag`，每个方法加 `@Operation(summary = "中文")`；
- DTO/VO 字段加 `@Schema(description = "中文")`；
- 全局 `SecurityScheme` 声明 `bearerAuth`，受保护接口标 `@SecurityRequirement(name = "bearerAuth")`；
- 构建时导出 `target/openapi.yaml`，交给前端；**契约变更必须先改注解并重新导出**，再通知前端。

## 10. 接口变更规则

| 变更 | 是否允许 | 做法 |
|------|----------|------|
| 新增可选字段 | 允许 | 直接加，前端忽略即可 |
| 新增必填字段 | 需通知 | 先与前端确认默认值 |
| 改字段名/语义 | 禁止 | 新增字段，旧字段保留一个版本 |
| 删字段 | 需通知 | 标记 deprecated，下一版删除 |
| 改 URL | 禁止 | 新增路径，旧路径保留转发 |
