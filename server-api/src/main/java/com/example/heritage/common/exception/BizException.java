package com.example.heritage.common.exception;

import com.example.heritage.common.result.ErrorCode;
import lombok.Getter;

/**
 * 业务异常。
 *
 * <p>只携带 {@link ErrorCode} 与可选的自定义文案，不携带堆栈语义的错误细节：
 * 堆栈由全局处理器记日志，返回给前端的只有码和一句人话。</p>
 */
@Getter
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public static BizException of(ErrorCode errorCode) {
        return new BizException(errorCode);
    }

    public static BizException of(ErrorCode errorCode, String message) {
        return new BizException(errorCode, message);
    }
}
