package com.ruoyi.clock.common;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 命令动作常量。
 *
 * @author clockcenter
 */
public final class CommandAction
{
    public static final String SWITCH_TEMPLATE = "switch_template";
    public static final String SET_BRIGHTNESS = "set_brightness";
    public static final String SET_TIME = "set_time";
    public static final String POWER_ON = "power_on";
    public static final String POWER_OFF = "power_off";
    public static final String REBOOT = "reboot";
    public static final String SEND_NOTICE = "send_notice";
    public static final String STOP_NOTICE = "stop_notice";
    public static final String SET_COUNTDOWN = "set_countdown";
    public static final String STOP_COUNTDOWN = "stop_countdown";
    public static final String SCREENSHOT = "screenshot";
    public static final String OPEN_SETTINGS = "open_settings";
    /** 在设备上打开接入配置页（可切换离线/在线模式）。 */
    public static final String OPEN_CONFIG = "open_config";
    public static final String SHELL = "shell";

    private static final Set<String> ALL = new HashSet<>(Arrays.asList(
            SWITCH_TEMPLATE, SET_BRIGHTNESS, SET_TIME, POWER_ON, POWER_OFF,
            REBOOT, SEND_NOTICE, STOP_NOTICE, SET_COUNTDOWN, STOP_COUNTDOWN, SCREENSHOT,
            OPEN_SETTINGS, OPEN_CONFIG, SHELL));

    private CommandAction()
    {
    }

    public static boolean isValid(String action)
    {
        return action != null && ALL.contains(action);
    }
}
