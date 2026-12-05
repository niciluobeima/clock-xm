#include "SMG.h"
#include "STDIO.H"

sbit SD = P2 ^ 0;
sbit SCK = P2 ^ 2;
sbit RCK = P2 ^ 1; // 置0：准备写入；置1：显示写入的数据

unsigned char code disp_code[] = {
    0x3F, //"0"
    0x06, //"1"
    0x5B, //"2"
    0x4F, //"3"
    0x66, //"4"
    0x6D, //"5"
    0x7D, //"6"
    0x07, //"7"
    0x7F, //"8"
    0x6F, //"9"
    0x00, //" "
    0x40, //"-"
    0x10, //"i"
    0x5E, //"d"
    0x48, //"="
    0x7C, //"b"
    0x77, //"A"
    0x54, //"n"
};

/**
 * @brief 向数码管驱动写入一字节
 *
 * @param byte
 */
void WR_595(unsigned char byte)
{
    unsigned char date;
    unsigned char b;

    date = byte;

    for (b = 0; b <= 7; b++)
    {
        if ((date & 0x80) == 0x80) // 最高位为1，则向SDATA_595发送1
            SD = 1;                // 发出数据的最高位
        else
            SD = 0;

        date <<= 1; // 左移位

        SCK = 0;
        _nop_();
        _nop_();
        SCK = 1; // 产生上升沿
    }
}

/**
 * @brief 数码管延时函数
 *
 */
void Delay200ms() //@11.0592MHz
{
    unsigned char i, j, k;

    i = 9;
    j = 104;
    k = 139;

    do
    {
        do
        {
            while (--k)
                ;
        } while (--j);
    } while (--i);
}

/**
 * @brief 数码管初始化测试函数
 *
 */
void SMG_Init(void)
{
    unsigned char i = 0;
    unsigned int j = 0;

    for (i = 0; i < 11; i++)
    {
        for (j = 0; j < 1000; j++)
        {
            RCK = 0;
            WR_595(disp_code[i] | 0x80);
            RCK = 1;
        }
        Delay200ms();
    }
}

/**
 * @brief 不定长数据拆分测试 用于正常显示
 *
 * @param value 要显示的数值
 * @param dis_value 数码管缓冲区
 * @param length 占用数码管长度
 * @param point_num 几位小数
 */
void dis_NDot_Pro(long value, unsigned char *dis_value, unsigned char length, unsigned char point_num)
{
    char i;
    unsigned char n = 0;
    unsigned char stop = 0;
    long copy = value;

    if (value < 0)
    {
        copy = (0 - copy);
    }

    for (i = 0; i < length; i++)
    {
        dis_value[i] = (copy / Simple_Pow(10, length - 1 - i)) % 10;

        if (dis_value[i] == 0 && stop == 0 && i != (length - 1))
        {
            dis_value[i] = 10;
        }
        else
        {
            stop = 1;
        }
    }

    if (point_num > 0)
    {
        if (length > 2)
        {
            for (i = length - 2; i >= 0; i--)
            {
                n++;

                if (dis_value[i] == 10)
                {
                    dis_value[i] = 0;
                }

                if (n == point_num)
                {
                    break;
                }
            }
        }
        else
        {
            if (value < 10)
            {
                dis_value[0] = 0;
            }
        }
    }

    if (value < 0)
    {
        for (i = 0; i < length; i++)
        {
            if (dis_value[i + 1] != 10)
            {
                dis_value[i] = 11;

                return;
            }
        }
    }
}

/**
 * @brief 高位无意义的0显示，且闪烁当前要修改的数
 *
 * @param digital 数码管结构体
 * @param dis_value 存放的数组
 */
void dis_Set(DigitalDisplayInfo digital, unsigned char *dis_value)
{
    unsigned char i = 0;
    unsigned char Set_Index_start = digital.index_start;
    unsigned char Set_Index_end = Set_Index_start + digital.length - 1;
    long copy = digital.value;

    if (copy < 0)
    {
        copy = 0 - copy;
    }

    for (i = 0; i < digital.length; i++)
    {
        dis_value[i] = (copy / Simple_Pow(10, digital.length - 1 - i)) % 10;
    }

    if (!digital.first_sec_not_show && digital.value < 0)
    {
        dis_value[0] = 11;
    }

    /*使当前指向的位数闪烁*/
    if ((Set_Index >= Set_Index_start) && (Set_Index <= Set_Index_end) && (Blink_Counter >= TT))
    {
        dis_value[Set_Index - Set_Index_start] = 10;

        if (digital.first_sec_not_show)
        {
            if (digital.value < 0)
            {
                dis_value[Set_Index - Set_Index_start] = 11;
            }
        }
    }
}

/**
 * @brief 设置显示辅助函数 - 处理负数显示的特殊情况
 *
 * 该函数专门处理负数显示的特殊情况，当数字值为负且不在编辑范围内时，
 * 根据值的大小选择不同的显示方式。对于小于-99的值，会进行除以10的处理
 * 并关闭小数点显示；对于其他负值，则正常显示。
 *
 * @param digital 数字显示信息结构体，包含以下成员：
 *                - value: 要显示的数值（长整型）
 *                - index_start: 显示起始索引
 *                - length: 显示长度
 *                - first_sec_not_show: 第一段不显示标志
 * @param dis_value 指向显示值数组的指针，用于存储处理后的显示数据
 * @param point 指向小数点控制变量的指针，用于控制小数点的显示状态
 *
 * @note 该函数仅在值为负且不在编辑范围内时执行处理
 * @see dis_NDot_Pro() 用于处理数字显示的核心函数
 */
void Set_Show_Helper(DigitalDisplayInfo digital, unsigned char *dis_value, unsigned char *point)
{
    // 检查数值是否为负数
    if (digital.value < 0)
    {
        // 检查当前编辑位置是否不在该数字的显示范围内
        if (Set_Index < digital.index_start || Set_Index > (digital.index_start + digital.length - 1))
        {
            // 如果数值小于-99，需要进行特殊处理
            if (digital.value < -99)
            {
                // 将数值除以10后显示（可能是为了适应显示位数限制）
                dis_NDot_Pro(digital.value / 10, dis_value, 3, 1);

                // 关闭小数点显示
                *point = 0x00;
            }
            else
            {
                // 对于-99到0之间的负值，正常显示
                dis_NDot_Pro(digital.value, dis_value, 3, 1);
            }
        }
    }
}

/**
 * @brief 数码管显示函数
 *
 */
void Display(void)
{
    unsigned char i = 0;

    unsigned char point_Tem = 0x80;
    unsigned char point_Hum = 0x80;

    unsigned char dis_Tem[3];
    unsigned char dis_Hum[3];

    dis_NDot_Pro(Temperature.value, dis_Tem, sizeof(dis_Tem), 1);
    dis_NDot_Pro(Humidity.value, dis_Hum, sizeof(dis_Hum), 1);

    /*确认是否处于“正常显示”状态*/
    if (Set_Count == State_Normal)
    {
        if (Temperature.value < -99 || Temperature.value > 999)
        {
            dis_NDot_Pro(Temperature.value / 10, dis_Tem, 3, 1);

            point_Tem = 0x00;
        }

        if (Humidity.value > 999)
        {
            dis_NDot_Pro(Humidity.value / 10, dis_Hum, 3, 1);

            point_Hum = 0x00;
        }
    }

    /*确认是否处于“设置状态”状态*/
    if (Set_Count != State_Normal)
    {
        for (i = 0; i < sizeof(dis_Tem); i++)
        {
            dis_Tem[i] = 10;
            dis_Hum[i] = 10;
        }

        point_Tem = 0x00;
        point_Hum = 0x00;
    }

    /*确认是否处于“设置补偿值”状态*/
    if (Set_Count == State_Set_Offsets)
    {
        dis_Set(Temperature.offsets, dis_Tem);
        dis_Set(Humidity.offsets, dis_Hum);

        point_Tem = 0x80;
        point_Hum = 0x80;
    }

    /*确认是否处于“设置量程上限”状态*/
    if (Set_Count == State_Set_Range_Max)
    {
        dis_Set(Temperature.range_max, dis_Tem);
        dis_Set(Humidity.range_max, dis_Hum);

        point_Tem = 0x80;
        point_Hum = 0x80;
    }

    /*确认是否处于“设置量程下限”状态*/
    if (Set_Count == State_Set_Range_Min)
    {
        dis_Set(Temperature.range_min, dis_Tem);
        dis_Set(Humidity.range_min, dis_Hum);

        point_Tem = 0x80;
        point_Hum = 0x80;
    }

    RCK = 0; // 准备写入

    WR_595(disp_code[dis_Hum[2]]);
    WR_595(disp_code[dis_Hum[1]] | point_Hum);
    WR_595(disp_code[dis_Hum[0]]);

    WR_595(disp_code[dis_Tem[2]]);
    WR_595(disp_code[dis_Tem[1]] | point_Tem);
    WR_595(disp_code[dis_Tem[0]]);

    RCK = 1; // 显示写入的数据
}