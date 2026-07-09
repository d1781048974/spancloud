package com.clouddrive.cloudspan.common;

import lombok.Data;

@Data
public class Result<T> {

    private int code;       // 200成功，其他失败
    private String msg;     // 提示信息
    private T data;         // 返回数据

    private Result(int code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    // 成功（有数据）
    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "成功", data);
    }

    // 成功（无数据）
    public static <T> Result<T> ok() {
        return new Result<>(200, "成功", null);
    }

    // 失败
    public static <T> Result<T> fail(int code, String msg) {
        return new Result<>(code, msg, null);
    }
}