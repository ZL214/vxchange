package com.vxchange.common;

import lombok.Getter;

/**
 * 业务异常：消息会直接展示给前端用户，所以要用大白话写。
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String message) {
        this(400, message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public static BizException of(String message) {
        return new BizException(message);
    }
}
