package com.example.oldcaresys.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "全局统一响应包装")
public class JsonResult<T> {
    @Schema(description = "业务状态码，成功固定为 200", example = "200")
    private int code;
    @Schema(description = "结果或错误提示", example = "success")
    private String msg;
    @Schema(description = "业务数据，错误时通常为 null")
    private T data;

    public static <T>JsonResult<T> ok() { return ok(null); }

    public static <T> JsonResult<T> ok(T data) {
        JsonResult<T> r = new JsonResult<>();
        r.setCode(200);
        r.setMsg("success");
        r.setData(data);
        return r;
    }


    public static  <T> JsonResult<T> error(String msg) {
        return error(500, msg);
    }

    public static <T> JsonResult<T> error(int code, String msg) {
        JsonResult<T> r = new JsonResult<T>();
        r.setCode(code);
        r.setMsg(msg);
        return r;
    }
}
