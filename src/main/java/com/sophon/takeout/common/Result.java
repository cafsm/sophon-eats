package com.sophon.takeout.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结果
 *
 * 约定四个状态码，全项目通用（HTTP 状态码始终是 200，真实状态放在 code 字段里）：
 *   code = 200    成功
 *   code = 400    参数问题：必填项为空、格式不对、两次密码不一致、查询不到数据
 *   code = 4001   业务错误：密码错、验证码错、账号被禁用、重复注册、登录锁定……
 *   code = 401    未登录 / 登录已失效，前端据此跳回登录页
 *
 * 400 和 4001 怎么分？
 *   用户「少填/填错格式」→ 400；账号和业务规则层面的失败 → 4001。
 *   这样前端可以统一提示「请检查输入」或「操作失败」，不用每个接口单独判断。
 *
 * 为什么要统一？前端只需要判断 code，不用为每个接口写一套错误处理。
 */
@Data
public class Result<T> implements Serializable {

    /** 成功 */
    public static final int SUCCESS = 200;
    /** 参数问题（为空 / 格式不对 / 查不到数据） */
    public static final int PARAM_ERROR = 400;
    /** 未登录 / 令牌失效 */
    public static final int UNAUTHORIZED = 401;
    /** 业务错误 */
    public static final int BIZ_ERROR = 4001;

    private Integer code;
    private String msg;
    private T data;

    public static <T> Result<T> success() {
        Result<T> r = new Result<>();
        r.code = SUCCESS;
        r.msg = "操作成功";
        return r;
    }

    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.code = SUCCESS;
        r.msg = "操作成功";
        r.data = data;
        return r;
    }

    public static <T> Result<T> success(String msg, T data) {
        Result<T> r = new Result<>();
        r.code = SUCCESS;
        r.msg = msg;
        r.data = data;
        return r;
    }

    /** 业务错误，默认 4001 */
    public static <T> Result<T> error(String msg) {
        return error(BIZ_ERROR, msg);
    }

    /** 指定状态码：400 参数问题 / 4001 业务错误 / 401 未登录 */
    public static <T> Result<T> error(Integer code, String msg) {
        Result<T> r = new Result<>();
        r.code = code;
        r.msg = msg;
        return r;
    }
}
