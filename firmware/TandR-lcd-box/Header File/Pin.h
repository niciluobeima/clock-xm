#ifndef _PIN_H_
#define _PIN_H_

#include "STC12C5A60S2.h"
#include "intrins.h"
#include "Pin.h"
#include "SMG.h"
#include "STC12xx_EEPROM.h"
#include "PCA.h"
#include "Uart.h"
#include "Key_Scan.h"

#define uchar unsigned char
#define uint unsigned int
#define ulong unsigned long

#define TT 20

#define Default_Temperature_Range_Max 999   // 默认温度量程上限
#define Default_Temperature_Range_Min -200  // 默认温度量程下限
#define Default_Humidity_Range_Max 999      // 默认湿度量程上限
#define Default_Humidity_Range_Min 0        // 默认湿度量程下限

typedef struct
{
    long value;                       // 数值
    unsigned char index_start;        // 起始索引
    unsigned char length;             // 数值的位数
    unsigned char first_sec_not_show; // 数码管首位是否显示负号
} DigitalDisplayInfo;

typedef struct
{
    long value;                   // 数值
    DigitalDisplayInfo offsets;   // 补偿值
    DigitalDisplayInfo range_max; // 量程上限
    DigitalDisplayInfo range_min; // 量程下限
} SensorData;

typedef enum
{
    State_Normal = 0,   // 正常显示
    State_Set_Offsets,  // 设置补偿值
    State_Set_Range_Max, // 设置量程上限
    State_Set_Range_Min, // 设置量程下限
    State_Over,         // 超出所有状态
} State;

extern unsigned char PCA_Counter;
extern unsigned char Blink_Counter;

extern unsigned char IR_Time;
extern unsigned int Set_Index;
extern State Set_Count;

extern SensorData Temperature; // 温度
extern SensorData Humidity;    // 湿度

extern void SetEdit_Pro(void);
extern void Constrain_SensorData(SensorData *sensor_data);
extern unsigned long Simple_Pow(unsigned long x, unsigned long y);
extern void Advance_Index(unsigned char index_max, unsigned char is_add);
extern void Advance_Index_Pro(unsigned int index_max, int length);

DigitalDisplayInfo DigitalDisplay_Init(long value, unsigned char channel, unsigned char length, unsigned char first_sec_not_show);

extern void SensorData_Init(void);

#include "json.h"

#endif