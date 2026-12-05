#include "Pin.h"

unsigned char PCA_Counter = 0;   // PCA中断次数计数器
unsigned char Blink_Counter = 0; // 数码管索引闪烁用计数器

unsigned char IR_Time = 0;  // 非“正常显示状态”时间计数器
unsigned int Set_Index = 0; // 指向当前要修改的数码管
State Set_Count = 0;        // 当前状态

SensorData Temperature;
SensorData Humidity;

/**
 * @brief 传感器相关参数初始化
 *
 */
void SensorData_Init(void)
{
    unsigned char index_start;
    unsigned char length;
    unsigned char first_sec_not_show = 0;

    index_start = 1;
    length = 3;
    first_sec_not_show = 1;

    Temperature.value = 0;
    Temperature.offsets = DigitalDisplay_Init(0, index_start, length, first_sec_not_show);
    Temperature.range_max = DigitalDisplay_Init(Default_Temperature_Range_Max, index_start, length, first_sec_not_show);
    Temperature.range_min = DigitalDisplay_Init(Default_Temperature_Range_Min, index_start, length, first_sec_not_show);

    index_start += length;
    length = 3;
    first_sec_not_show = 1;

    Humidity.value = 0;
    Humidity.offsets = DigitalDisplay_Init(0, index_start, length, first_sec_not_show);
    Humidity.range_max = DigitalDisplay_Init(Default_Humidity_Range_Max, index_start, length, first_sec_not_show);
    Humidity.range_min = DigitalDisplay_Init(Default_Humidity_Range_Min, index_start, length, first_sec_not_show);
}

/**
 * @brief 数码管相关参数初始化
 *
 * @param value 初始值
 * @param index_start 起始索引
 * @param length 占用的数码管数量
 * @param first_sec_not_show 是否显示第一个数码管
 * @return DigitalDisplayInfo
 */
DigitalDisplayInfo DigitalDisplay_Init(long value, unsigned char index_start, unsigned char length, unsigned char first_sec_not_show)
{
    DigitalDisplayInfo digital;

    digital.value = value;
    digital.index_start = index_start;
    digital.length = length;
    digital.first_sec_not_show = first_sec_not_show;

    return digital;
}

/**
 * @brief 当处于非“正常显示”状态时，经过一定时间，退出当前状态，返回“正常显示”状态
 *
 */
void SetEdit_Pro(void)
{

    if (IR_Time >= 10)
    {
        IR_Time = 0;
        Set_Count = State_Normal;
        Set_Index = 0;
    }
}

/**
 * @brief 将数据限制在量程范围内
 *
 * @param sensor_data
 */
void Constrain_SensorData(SensorData *sensor_data)
{
    if (sensor_data->value > sensor_data->range_max.value)
    {
        sensor_data->value = sensor_data->range_max.value;
    }
    else if (sensor_data->value < sensor_data->range_min.value)
    {
        sensor_data->value = sensor_data->range_min.value;
    }
}

/**
 * @brief 简单的幂运算
 *
 * @param x 底数
 * @param y 指数
 * @return unsigned long x的y次方
 * @note x与y均为正整数
 */
unsigned long Simple_Pow(unsigned long x, unsigned long y)
{
    unsigned long base = 1;

    if (y == 0)
    {
        return 1;
    }

    while (y--)
    {
        base *= x;
    }

    return base;
}

/**
 * @brief 辅助函数 索引循环
 *
 * @param index_max 索引上限 如温度、湿度各占3位数码管，索引上限为6
 * @param is_add 1:索引加1 0:索引减1
 */
void Advance_Index(unsigned char index_max, unsigned char is_add)
{
    Set_Index += is_add ? 1 : -1;

    Blink_Counter = 25;

    if (is_add)
    {
        if (Set_Index > index_max)
        {
            Set_Index = 1;
        }
    }
    else
    {
        if (Set_Index < 1)
        {
            Set_Index = index_max;
        }
    }
}

/**
 * @brief 辅助函数 索引循环
 *
 * @param index_max 索引上限 如温度、湿度各占3位数码管，索引上限为6
 * @param length 索引加减长度
 */
void Advance_Index_Pro(unsigned int index_max, int length)
{
    Blink_Counter = 25;

    if (length > 0)
    {
        Set_Index += length;

        if (Set_Index > index_max)
        {
            Set_Index -= index_max;
        }
    }
    else
    {
        if (Set_Index > (0 - length))
        {
            Set_Index += length;
        }
        else
        {
            Set_Index = index_max - ((0 - length) - Set_Index);
        }
    }
}
