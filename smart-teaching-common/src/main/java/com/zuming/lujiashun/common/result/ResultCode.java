package com.zuming.lujiashun.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一状态码枚举
 */
@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),

    // === 参数校验 ===
    PARAM_ERROR(400, "参数校验失败"),
    PARAM_MISSING(4001, "缺少必要参数"),

    // === 认证授权 ===
    UNAUTHORIZED(401, "未登录或Token已过期"),
    FORBIDDEN(403, "权限不足"),
    TOKEN_INVALID(4011, "Token无效"),

    // === 业务异常 ===
    NOT_FOUND(404, "资源不存在"),
    BUSINESS_ERROR(5001, "业务处理异常"),
    DUPLICATE_KEY(5002, "数据重复"),

    // === 远程调用 ===
    RPC_ERROR(5003, "远程服务调用失败"),

    // === AI ===
    AI_SERVICE_ERROR(5004, "AI服务异常"),
    AI_TIMEOUT(5005, "AI服务超时"),

    // === 网关 ===
    GATEWAY_TIMEOUT(504, "网关超时"),
    SERVICE_UNAVAILABLE(503, "服务暂不可用");

    private final int code;
    private final String message;
}
