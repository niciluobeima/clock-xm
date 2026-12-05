package com.ruoyi.clock.common;

/**
 * 命令状态常量。
 *
 * @author clockcenter
 */
public final class CommandStatus
{
    public static final String PENDING = "pending";
    public static final String DELIVERED = "delivered";
    public static final String RUNNING = "running";
    public static final String ACKED = "acked";
    public static final String DONE = "done";
    public static final String TIMEOUT = "timeout";
    public static final String FAILED = "failed";

    private CommandStatus()
    {
    }
}
