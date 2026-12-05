#ifndef _QY_H_
#define _QY_H_

#include "Pin.h"

typedef enum
{
    RED = 0x01,    // 红色
    GREEN = 0x02,  // 绿色
    YELLOW = 0x03, // 黄色
    BLUE = 0x04,   // 蓝色
    PURPLE = 0x05, // 紫色
    CYAN = 0x06,   // 青色
    WHITE = 0x07,  // 白色
} Colour;

typedef enum
{
    SONG = 0x01, // 宋体
    KAI = 0x02,  // 楷体
    HEI = 0x03,  // 黑体
    LI = 0x04,   // 隶书
    XING = 0x05, // 行书
} Font;

typedef enum
{
    S12 = 0x00, // 12*12
    S16 = 0x01, // 16×16
    S24 = 0x02, // 24×24
    S32 = 0x03, // 32×32
    S48 = 0x04, // 48×48
    S64 = 0x05, // 64×64
    S80 = 0x06, // 80×80
    S96 = 0x07, // 96×96
} Size;

typedef struct
{
    unsigned int x, y;   // 坐标
    unsigned char color; // 颜色
    unsigned char size;  // 字体大小
    unsigned char font;  // 字体
} LED_POSITION;

typedef struct
{
    long value;                       // 数值
    unsigned char index_start;        // 起始索引
    unsigned char length;             // 数值的位数
    unsigned char first_sec_not_show; // 数码管首位是否显示负号
    unsigned char decimal_places;     // 小数位数
    unsigned char update_flag;        // 更新标志位
} DigitalDisplayInfo;

typedef struct
{
    long value;                     // 数值
    DigitalDisplayInfo offsets;     // 补偿值
    DigitalDisplayInfo warning_max; // 报警上限
    DigitalDisplayInfo warning_min; // 报警下限
    DigitalDisplayInfo range_max;   // 量程上限
    DigitalDisplayInfo range_min;   // 量程下限
    LED_POSITION led_pos;           // 显示位置
} SensorData;

extern SensorData Temperature;   // 温度
extern SensorData Humidity;      // 湿度
extern SensorData Diff_pressure; // 压差
extern SensorData Dew_point;     // 露点

extern unsigned char change_page_flag;
extern unsigned int QY_Counter;
extern unsigned char QY_Page;
extern bit Power_Status; // 电源状态标志位

extern void SendToQY_Time();
extern void SendAddr_Info_Pro(LED_POSITION *led_pos, unsigned char str[], unsigned char str_Length);
extern void SendAddr_Pro(unsigned int addr_X, unsigned int addr_Y, unsigned char str[], unsigned char str_Length, unsigned char colour, unsigned char font, unsigned char size);
extern void SendGB2312_Pro(unsigned char UID, unsigned int height, unsigned int width, unsigned char str[], unsigned int str_Length, unsigned char dis_Mode, unsigned char colour, unsigned char font, unsigned char size, unsigned char stay);
extern void ShiftPage(unsigned char page);
extern void Power_On_Off(unsigned char on_off);
extern void Constrain_SensorData(SensorData *sensor_data);

#endif
