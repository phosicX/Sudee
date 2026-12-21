package com.sudee.backend.common;

import org.springframework.http.HttpStatus;

/**
 * 产品规范 7.2 节定义的错误码。
 */
public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "参数校验失败"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "请先登录"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "手机号或密码错误"),
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, "账号已被禁用"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "无权执行该操作"),
    RIDER_NOT_APPROVED(HttpStatus.FORBIDDEN, "骑手尚未通过审核"),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "订单不存在"),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "用户不存在"),
    DISTRICT_NOT_FOUND(HttpStatus.NOT_FOUND, "区域不存在"),
    PHONE_ALREADY_REGISTERED(HttpStatus.CONFLICT, "手机号已注册"),
    ORDER_STATE_CONFLICT(HttpStatus.CONFLICT, "当前订单状态不允许该操作"),
    ORDER_ALREADY_TAKEN(HttpStatus.CONFLICT, "订单已被抢或已取消"),
    RIDER_NOT_PENDING(HttpStatus.CONFLICT, "该骑手不是待审核状态"),
    CANNOT_DISABLE_ADMIN(HttpStatus.CONFLICT, "不能禁用管理员账号"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "服务器内部错误"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "资源不存在"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "请求方法不支持");

    private final HttpStatus httpStatus;
    private final String message;

    ErrorCode(HttpStatus httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
