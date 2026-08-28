package com.example.oldcaresys.common;

import lombok.Data;

@Data
public class BizException extends RuntimeException {
    private int code;
    public BizException(String message) {
        super(message);
        this.code = 500;
    }

    public BizException(String message,int code){
        super(message);
        this.code = code;
    }
}
