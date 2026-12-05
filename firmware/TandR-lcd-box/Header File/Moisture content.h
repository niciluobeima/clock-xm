#ifndef __MOISTURE_CONTENT_H__
#define __MOISTURE_CONTENT_H__

#include "Pin.h"

/*
 * 【宏定义函数】C_TO_K
 * 功能：将摄氏温度转换为开尔文温度（热力学温度）
 * 公式：开尔文温度 = 摄氏温度 + 273.15
 */
#define C_TO_K(celsius) ((celsius) + 273.15)

extern unsigned int moisture_content_counter;

extern void Get_Moisture_Content();

#endif