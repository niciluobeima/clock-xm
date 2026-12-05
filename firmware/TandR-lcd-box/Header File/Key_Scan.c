#include "Key_Scan.h"

#define KEY_CHECK_COUNT 3

sbit Mov = P3 ^ 6;
sbit Set = P3 ^ 7;
sbit Add = P3 ^ 5;
sbit War = P3 ^ 4;

bit Flag_Add = 0; // 按键“加数”确认触发标志位
bit Flag_Mov = 0; // 按键“移位”确认触发标志位
bit Flag_Set = 0; // 按键“设置”确认触发标志位
bit Flag_War = 0; // 按键“报警”确认触发标志位

bit b1 = 0; // Key_1按下标志位
bit b2 = 0; // Key_2按下标志位
bit b3 = 0; // Key_3按下标志位
bit b4 = 0; // Key_4按下标志位

unsigned char t1 = 0; // Key_1按下计数器
unsigned char t2 = 0; // Key_2按下计数器
unsigned char t3 = 0; // Key_3按下计数器
unsigned char t4 = 0; // Key_4按下计数器

/**
 * @brief 按键加数整合测试 2位数 用于修改时间
 *
 * @param value 要修改的数值
 * @param channel 通道
 * @param max value上限
 * @param min value下限
 */
void key_add_2dot_handle(unsigned char *value, unsigned char channel, unsigned char max, unsigned char min)
{
    unsigned char num[2] = 0;
    num[0] = *value / 10 % 10;
    num[1] = *value % 10;

    if (Set_Index == (1 + (channel - 1) * 2))
    {
        num[0]++;

        if (num[0] > (max / 10))
        {
            num[0] = 0;
        }
    }
    else if (Set_Index == (2 + (channel - 1) * 2))
    {
        num[1]++;

        if ((num[0] * 10 + num[1]) > max || num[1] > 9)
        {
            num[1] = 0;
        }
    }

    *value = num[0] * 10 + num[1];

    if (*value < min)
    {
        *value = min;
    }
}

/**
 * @brief 按键加数整合测试
 *
 * @param digital
 * @param is_signal 值是否有符号
 */
void Key_Add_Handle(DigitalDisplayInfo *digital, unsigned char is_signal)
{
    unsigned char i = 0;
    unsigned char sec_flag = 1;
    unsigned long num[10] = 0;
    long value_copy = digital->value;

    if (value_copy < 0)
    {
        value_copy = (0 - value_copy);

        num[0] = (value_copy / Simple_Pow(10, (digital->length - 1))) % 10;

        if (digital->first_sec_not_show == 0)
        {
            num[0] = 10;
        }
    }
    else
    {
        sec_flag = 0;
        num[0] = (value_copy / Simple_Pow(10, (digital->length - 1))) % 10;
    }

    for (i = 1; i < digital->length; i++)
    {
        num[i] = (value_copy / Simple_Pow(10, digital->length - 1 - i)) % 10;
    }

    for (i = 0; i < digital->length; i++)
    {
        if (Set_Index == (digital->index_start + i))
        {
            num[i]++;

            if (num[i] > 9)
            {
                num[i] = 0;

                if (is_signal)
                {
                    if (i == 0)
                    {
                        if (sec_flag == 0)
                        {
                            sec_flag = 1;

                            if ((value_copy % Simple_Pow(10, digital->length - 1)) == 0)
                            {
                                num[digital->length - 1] = 1;
                            }
                        }
                        else
                        {
                            sec_flag = 0;
                        }
                    }
                }
            }
        }
    }

    value_copy = 0;

    for (i = 0; i < digital->length; i++)
    {
        value_copy += num[i] * Simple_Pow(10, digital->length - 1 - i);
    }

    if (sec_flag)
    {
        if (digital->first_sec_not_show == 0)
        {
            value_copy -= num[0] * Simple_Pow(10, digital->length - 1);
        }

        digital->value = (0 - value_copy);
    }
    else
    {
        digital->value = value_copy;
    }
}

/**
 * @brief 按键功能设置
 *
 */
void Key_Set(void)
{
    /************设置************/
    if (Flag_Set == 1)
    {
        Flag_Set = 0;

        Set_Count++; // 进入下一状态

        Set_Index = 1; // 指向首位

        /*超出当前所有状态*/
        if (Set_Count >= State_Over)
        {
            Set_Count = State_Normal; // 回到初始状态
            Set_Index = 0;            // 设置指针归零

            SAVETHU = 1; // 保存使能
        }
    }

    /************加数************/
    if (Flag_Add == 1)
    {
        Flag_Add = 0;

        if (Set_Index != State_Normal)
        {
            /*确认当前是否处于“设置补偿值”状态*/
            if (Set_Count == State_Set_Offsets)
            {
                Key_Add_Handle(&Temperature.offsets, 1);
                Key_Add_Handle(&Humidity.offsets, 1);
            }

            /*确认当前是否处于“设置量程上限”状态*/
            if (Set_Count == State_Set_Range_Max)
            {
                Key_Add_Handle(&Temperature.range_max, 1);
                Key_Add_Handle(&Humidity.range_max, 1);
            }

            /*确认当前是否处于“设置量程下限”状态*/
            if (Set_Count == State_Set_Range_Min)
            {
                Key_Add_Handle(&Temperature.range_min, 1);
                Key_Add_Handle(&Humidity.range_min, 1);
            }

            Blink_Counter = 5;
        }
    }

    /************移位************/
    if (Flag_Mov == 1)
    {
        Flag_Mov = 0;

        if (Set_Count != State_Normal)
        {
            switch (Set_Count)
            {

            case State_Set_Offsets:   // 确认当前处于“设置补偿值”状态
            case State_Set_Range_Max: // 确认当前处于“设置量程上限”状态
            case State_Set_Range_Min: // 确认当前处于“设置量程下限”状态
                Advance_Index(6, 1);
                break;

            default:
                break;
            }
        }
    }
}

/**
 * @brief 非阻塞式按键扫描 循环执行 放入主函数或定时中断中
 *
 */
void Key_Pro(void)
{
    /***************设置*******************/
    if (Set == 0)
    {
        t1++;

        if (t1 >= KEY_CHECK_COUNT && b1 == 1)
        {
            b1 = 0;
            Flag_Set = 1;
            IR_Time = 0;
        }
    }
    else
    {
        b1 = 1;
        t1 = 0;
    }

    /***************加数*******************/
    if (Add == 0)
    {
        t2++;

        if (t2 >= KEY_CHECK_COUNT && b2 == 1)
        {
            b2 = 0;
            Flag_Add = 1;
            IR_Time = 0;
        }
    }
    else
    {
        b2 = 1;
        t2 = 0;
    }

    /***************移位*******************/
    if (Mov == 0)
    {
        t3++;

        if (t3 >= KEY_CHECK_COUNT && b3 == 1)
        {
            b3 = 0;
            Flag_Mov = 1;
            IR_Time = 0;
        }
    }
    else
    {
        b3 = 1;
        t3 = 0;
    }

    /***************报警*******************/
    if (War == 0)
    {
        t4++;

        if (t4 >= KEY_CHECK_COUNT && b4 == 1)
        {
            b4 = 0;
            Flag_War = 1;
            IR_Time = 0;
        }
    }
    else
    {
        b4 = 1;
        t4 = 0;
    }
}
