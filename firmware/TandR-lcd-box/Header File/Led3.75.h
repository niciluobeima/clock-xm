#ifndef _LED3_75_H_
#define _LED3_75_H_

#include "Pin.h"

#if 0
/* LED屏接口定义 */
sbit RED_UP = P1 ^ 4;     /* 74HC595红色数据输入端口 上行*/
sbit RED_DOWN = P1 ^ 5;   /* 74HC595红色数据输入端口 下行*/
sbit GREEN_UP = P2 ^ 7;   /* 74HC595绿色数据输入端口 上行*/
sbit GREEN_DOWN = P1 ^ 2; /* 74HC595绿色数据输入端口 下行*/
sbit STB = P2 ^ 5;        /* 74HC595数据锁存端 */
sbit CLK = P2 ^ 6;        /* 74HC595移位脉冲 */
sbit EN = P1 ^ 3;         /* 74HC138行扫描端 使能信号 */
#endif

#if 0
/* LED屏接口定义 */
sbit RED_UP = P1 ^ 5;     /* 74HC595红色数据输入端口 上行*/
sbit RED_DOWN = P1 ^ 6;   /* 74HC595红色数据输入端口 下行*/
sbit GREEN_UP = P0 ^ 4;   /* 74HC595绿色数据输入端口 上行*/
sbit GREEN_DOWN = P0 ^ 5; /* 74HC595绿色数据输入端口 下行*/
sbit STB = P0 ^ 6;        /* 74HC595数据锁存端 */
sbit CLK = P0 ^ 7;        /* 74HC595移位脉冲 */
sbit EN = P1 ^ 4;         /* 74HC138行扫描端 使能信号 */
#endif

#if 1
/* LED屏接口定义 */
sbit RED_UP = P3 ^ 3;     /* 74HC595红色数据输入端口 上行*/
sbit RED_DOWN = P3 ^ 4;   /* 74HC595红色数据输入端口 下行*/
sbit GREEN_UP = P0 ^ 4;   /* 74HC595绿色数据输入端口 上行*/
sbit GREEN_DOWN = P0 ^ 5; /* 74HC595绿色数据输入端口 下行*/
sbit STB = P0 ^ 6;        /* 74HC595数据锁存端 */
sbit CLK = P0 ^ 7;        /* 74HC595移位脉冲 */
sbit EN = P1 ^ 0;         /* 74HC138行扫描端 使能信号 */
#endif

extern void Led_Init(void);
extern void LedDisplay(void);

#endif