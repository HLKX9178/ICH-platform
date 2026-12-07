package com.example.heritage.common.result;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 统一错误码。
 *
 * <p>编码规则：HTTP 状态码 + 两位序号。这样前端只看数字就知道该弹什么提示、要不要跳登录页，
 * 不必维护一张对照表。</p>
 *
 * <p>新增错误码时同步更新 {@code docs/api/接口文档-*.md} 对应模块的错误码表。</p>
 */
@Getter
public enum ErrorCode {

    PARAM_INVALID(40001, HttpStatus.BAD_REQUEST, "参数校验失败"),
    BAD_REQUEST(40002, HttpStatus.BAD_REQUEST, "请求格式有误"),

    UNAUTHORIZED(40101, HttpStatus.UNAUTHORIZED, "请先登录"),
    TOKEN_EXPIRED(40102, HttpStatus.UNAUTHORIZED, "登录已过期，请重新登录"),
    ACCOUNT_DISABLED(40103, HttpStatus.UNAUTHORIZED, "账号已被禁用，请联系管理员"),
    BAD_CREDENTIALS(40104, HttpStatus.UNAUTHORIZED, "用户名或密码错误"),

    FORBIDDEN(40301, HttpStatus.FORBIDDEN, "没有操作权限"),
    NOT_OWNER(40302, HttpStatus.FORBIDDEN, "只能操作自己的数据"),

    NOT_FOUND(40401, HttpStatus.NOT_FOUND, "资源不存在"),

    STATE_CONFLICT(40901, HttpStatus.CONFLICT, "当前状态不允许该操作"),
    LINEAGE_CYCLE(40902, HttpStatus.CONFLICT, "师承关系不能形成环"),
    STOCK_NOT_ENOUGH(40903, HttpStatus.CONFLICT, "库存不足"),
    DUPLICATE_SIGNUP(40904, HttpStatus.CONFLICT, "请勿重复报名"),
    DUPLICATE_DATA(40905, HttpStatus.CONFLICT, "数据已存在"),

    TOO_MANY_REQUESTS(42901, HttpStatus.TOO_MANY_REQUESTS, "操作过于频繁，请稍后再试"),

    INTERNAL_ERROR(50000, HttpStatus.INTERNAL_SERVER_ERROR, "服务器开小差了，请稍后再试"),
    EXTERNAL_UNAVAILABLE(50301, HttpStatus.SERVICE_UNAVAILABLE, "外部服务暂时不可用");

    private final int code;
    private final HttpStatus status;
    private final String message;

    ErrorCode(int code, HttpStatus status, String message) {
        this.code = code;
        this.status = status;
        this.message = message;
    }
}
