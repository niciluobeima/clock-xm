#ifndef _Key_SCAN_H_
#define _Key_SCAN_H_

#include "Pin.h"

// 按键事件定义
typedef enum
{
    KEY_EVENT_NONE = 0,        // 无事件
    KEY_EVENT_SHORT_PRESS,     // 短按
    KEY_EVENT_LONG_PRESS,      // 长按
    KEY_EVENT_DOUBLE_CLICK,    // 双击
    KEY_EVENT_LONG_HOLD_START, // 连续长按开始
    KEY_EVENT_LONG_HOLD        // 连续长按
} KeyEvent;

// 按键状态定义
typedef enum
{
    KEY_STATE_RELEASED = 0, // 释放状态
    KEY_STATE_DEBOUNCE,     // 消抖中
    KEY_STATE_PRESSED,      // 已按下
    KEY_STATE_WAIT_RELEASE, // 等待释放(用于单击判断)
    KEY_STATE_WAIT_DOUBLE,  // 等待双击
    KEY_STATE_LONG_PRESS,   // 长按
    KEY_STATE_LONG_HOLD     // 连续长按
} KeyState;

// 按键配置参数
typedef struct
{
    unsigned int scan_interval;      // 扫描间隔(ms)
    unsigned int debounce_time;      // 消抖时间(ms)
    unsigned int long_press_time;    // 长按时间(ms)
    unsigned int double_click_time;  // 双击间隔时间(ms)
    unsigned int long_hold_interval; // 连续长按间隔(ms)
} KeyConfig;

// 按键检测器结构体
typedef struct
{
    // 配置
    KeyConfig config;

    // 状态变量
    KeyState state;
    KeyEvent event;

    // 计时器
    unsigned long press_timer;
    unsigned long release_timer;
    unsigned long double_click_timer;

    // 电平状态
    unsigned char current_level;
    unsigned char last_level;
    unsigned char stable_level;

    // 计数器
    unsigned char click_count;

    // 统计信息
    unsigned long total_press_count;
    unsigned long short_press_count;
    unsigned long long_press_count;
    unsigned long double_click_count;
    unsigned long long_hold_count;
} KeyDetector;

extern void Key_Pro(void);
extern void Key_Set(void);

#endif