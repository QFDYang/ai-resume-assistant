package com.airesume.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class R<T> {
    private int code;
    private String msg;
    private T data;

    public static <T> R<T> ok(T data) { return new R<>(200, "ok", data); }
    public static <T> R<T> ok() { return new R<>(200, "ok", null); }
    public static <T> R<T> fail(int code, String msg) { return new R<>(code, msg, null); }
}