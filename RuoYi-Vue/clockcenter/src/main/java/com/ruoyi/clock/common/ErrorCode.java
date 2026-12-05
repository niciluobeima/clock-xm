package com.ruoyi.clock.common;

import java.util.HashMap;
import java.util.Map;

/**
 * 统一错误码表。
 * 分段规则：0=成功；1xxxx=通用；2xxxx=鉴权；3xxxx=设备；4xxxx=模板；5xxxx=命令。
 *
 * @author clockcenter
 */
public final class ErrorCode
{
    // ---- 成功 ----
    public static final int OK = 0;

    // ---- 通用 (1xxxx) ----
    public static final int BAD_REQUEST = 10000;
    public static final int NOT_FOUND = 10001;
    public static final int INTERNAL_ERROR = 10002;
    public static final int INVALID_BODY = 10003;
    public static final int CONFLICT = 10004;

    // ---- 鉴权 (2xxxx) ----
    public static final int NO_CREDENTIAL = 20000;
    public static final int INVALID_APP_KEY = 20001;
    public static final int INVALID_APP_SECRET = 20002;
    public static final int INVALID_TOKEN = 20003;
    public static final int FORBIDDEN = 20004;
    public static final int CREDENTIAL_DISABLED = 20005;

    // ---- 设备 (3xxxx) ----
    public static final int DEVICE_NOT_FOUND = 30000;
    public static final int DEVICE_ID_INVALID = 30001;
    public static final int DEVICE_OFFLINE = 30002;
    public static final int DEVICE_SECRET_INVALID = 30003;

    // ---- 模板 (4xxxx) ----
    public static final int TEMPLATE_NOT_FOUND = 40000;
    public static final int TEMPLATE_INVALID = 40001;
    public static final int TEMPLATE_VERSION_CONFLICT = 40002;
    public static final int TEMPLATE_NAME_EXISTS = 40003;

    // ---- 命令 (5xxxx) ----
    public static final int COMMAND_ACTION_INVALID = 50000;
    public static final int COMMAND_TIMEOUT = 50001;
    public static final int COMMAND_DUPLICATE = 50002;
    public static final int COMMAND_QUEUE_FULL = 50003;

    private static final Map<Integer, String> MESSAGES = new HashMap<>();

    static
    {
        MESSAGES.put(OK, "success");
        MESSAGES.put(BAD_REQUEST, "参数错误");
        MESSAGES.put(NOT_FOUND, "资源不存在");
        MESSAGES.put(INTERNAL_ERROR, "服务器内部错误");
        MESSAGES.put(INVALID_BODY, "请求体格式错误");
        MESSAGES.put(CONFLICT, "操作冲突或重复");
        MESSAGES.put(NO_CREDENTIAL, "未提供凭证");
        MESSAGES.put(INVALID_APP_KEY, "AppKey 无效");
        MESSAGES.put(INVALID_APP_SECRET, "AppSecret 错误");
        MESSAGES.put(INVALID_TOKEN, "Token 无效或已过期");
        MESSAGES.put(FORBIDDEN, "无权限访问");
        MESSAGES.put(CREDENTIAL_DISABLED, "凭证已被禁用");
        MESSAGES.put(DEVICE_NOT_FOUND, "设备不存在");
        MESSAGES.put(DEVICE_ID_INVALID, "设备标识格式非法");
        MESSAGES.put(DEVICE_OFFLINE, "设备离线");
        MESSAGES.put(DEVICE_SECRET_INVALID, "设备密钥错误");
        MESSAGES.put(TEMPLATE_NOT_FOUND, "模板不存在");
        MESSAGES.put(TEMPLATE_INVALID, "模板参数非法");
        MESSAGES.put(TEMPLATE_VERSION_CONFLICT, "模板版本冲突");
        MESSAGES.put(TEMPLATE_NAME_EXISTS, "模板名称已存在");
        MESSAGES.put(COMMAND_ACTION_INVALID, "命令动作非法");
        MESSAGES.put(COMMAND_TIMEOUT, "命令超时");
        MESSAGES.put(COMMAND_DUPLICATE, "命令重复");
        MESSAGES.put(COMMAND_QUEUE_FULL, "设备命令队列已满");
    }

    private ErrorCode()
    {
    }

    public static String getMessage(int code)
    {
        return MESSAGES.getOrDefault(code, "未知错误");
    }
}
