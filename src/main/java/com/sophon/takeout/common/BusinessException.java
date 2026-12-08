package com.sophon.takeout.common;

/**
 * 业务异常
 *
 * 用法：service 层发现业务规则不满足时，直接 throw new BusinessException("验证码不正确")。
 * 不用写 try-catch —— 由 GlobalExceptionHandler 统一捕获并转成 Result。
 *
 * 默认状态码 4001（业务错误）；
 * 参数为空、格式不对、查不到数据这类问题，传 code = Result.PARAM_ERROR(400)：
 *   throw new BusinessException(Result.PARAM_ERROR, "手机号格式不正确");
 *
 * 好处：业务代码只关心「什么时候该拦」，不关心「怎么返回给前端」。
 */
public class BusinessException extends RuntimeException {

    /** 返回给前端的状态码，默认业务错误 4001 */
    private final int code;

    public BusinessException(String message) {
        this(Result.BIZ_ERROR, message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
