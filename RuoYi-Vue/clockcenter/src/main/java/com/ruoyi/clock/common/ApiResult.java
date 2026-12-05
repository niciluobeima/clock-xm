package com.ruoyi.clock.common;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 统一 API 返回格式。
 * 所有接口统一返回：{ "code": 0, "message": "success", "data": {...} }
 * data 为空时不输出该字段（与 .NET 版 ApiResult 行为一致）。
 *
 * @author clockcenter
 */
public class ApiResult<T>
{
    private int code;

    private String message = "";

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private T data;

    public ApiResult()
    {
    }

    public ApiResult(int code, String message, T data)
    {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> ApiResult<T> success(T data)
    {
        return success(data, "success");
    }

    public static <T> ApiResult<T> success(T data, String message)
    {
        return new ApiResult<>(ErrorCode.OK, message, data);
    }

    public static <T> ApiResult<T> fail(int code)
    {
        return fail(code, null);
    }

    public static <T> ApiResult<T> fail(int code, String message)
    {
        return new ApiResult<>(code, message == null ? ErrorCode.getMessage(code) : message, null);
    }

    public int getCode()
    {
        return code;
    }

    public void setCode(int code)
    {
        this.code = code;
    }

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
    }

    public T getData()
    {
        return data;
    }

    public void setData(T data)
    {
        this.data = data;
    }
}
