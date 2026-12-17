package com.knowledgegraph.exception;

import com.knowledgegraph.common.ResultCode;

public class BusinessException extends RuntimeException{
    private final Integer code;
    public BusinessException(ResultCode rc) {
        super(rc.getMessage());
        this.code = rc.getCode();
    }
    public Integer getCode() {
        return code;
    }
}
