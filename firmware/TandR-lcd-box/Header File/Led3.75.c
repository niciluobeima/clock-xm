#include "Led3.75.h"

unsigned char row = 0;

unsigned char code Data[][16] = {

    {0x00, 0x00, 0x00, 0x38, 0x6C, 0xC6, 0xC6, 0xC6, 0xC6, 0xC6, 0xC6, 0xC6, 0x6C, 0x38, 0x00, 0x00}, /*"0",0*/

    {0x00, 0x00, 0x00, 0x30, 0x3C, 0x30, 0x30, 0x30, 0x30, 0x30, 0x30, 0x30, 0x30, 0xFC, 0x00, 0x00}, /*"1",1*/

    {0x00, 0x00, 0x00, 0x7C, 0xC6, 0xC6, 0xC6, 0xC0, 0x60, 0x30, 0x18, 0x0C, 0xC6, 0xFE, 0x00, 0x00}, /*"2",2*/

    {0x00, 0x00, 0x00, 0x7C, 0xC6, 0xC6, 0xC0, 0x60, 0x38, 0x60, 0xC0, 0xC6, 0xC6, 0x7C, 0x00, 0x00}, /*"3",3*/

    {0x00, 0x00, 0x00, 0x60, 0x70, 0x70, 0x78, 0x6C, 0x6C, 0x66, 0xFE, 0x60, 0x60, 0xF8, 0x00, 0x00}, /*"4",4*/

    {0x00, 0x00, 0x00, 0xFE, 0x06, 0x06, 0x06, 0x3E, 0x66, 0xC0, 0xC0, 0xC6, 0x66, 0x3C, 0x00, 0x00}, /*"5",5*/

    {0x00, 0x00, 0x00, 0x38, 0x6C, 0x06, 0x06, 0x7E, 0xCE, 0xC6, 0xC6, 0xC6, 0xCC, 0x78, 0x00, 0x00}, /*"6",6*/

    {0x00, 0x00, 0x00, 0xFE, 0xC6, 0x60, 0x60, 0x30, 0x30, 0x18, 0x18, 0x18, 0x18, 0x18, 0x00, 0x00}, /*"7",7*/

    {0x00, 0x00, 0x00, 0x7C, 0xC6, 0xC6, 0xC6, 0x6C, 0x38, 0x6C, 0xC6, 0xC6, 0xC6, 0x7C, 0x00, 0x00}, /*"8",8*/

    {0x00, 0x00, 0x00, 0x3C, 0x66, 0xC6, 0xC6, 0xC6, 0xE6, 0xFC, 0xC0, 0xC0, 0x6C, 0x38, 0x00, 0x00}, /*"9",9*/

    {0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00}, /*" ",10*/

    {0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0xFE, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00}, /*"-",11*/
};

/**
 * @brief 延时100us
 *
 */
void Delay100us(void) //@30.000MHz
{
    unsigned char data i, j;

    _nop_();
    _nop_();
    i = 3;
    j = 231;
    do
    {
        while (--j)
            ;
    } while (--i);
}

void Delay500us(void) //@30.000MHz
{
    unsigned char data i, j;

    _nop_();
    _nop_();
    i = 15;
    j = 147;
    do
    {
        while (--j)
            ;
    } while (--i);
}

/**
 * @brief 初始化LED屏
 *
 */
void Led_Init(void)
{
    P1M0 |= 0x01;
    P1M1 &= ~0x01;

    EN = 0;
    RED_UP = 0;
    RED_DOWN = 0;
    GREEN_UP = 0;
    GREEN_DOWN = 0;
}

/**
 * @brief 双色板发送数据
 *
 * @param RedUp 红色数据
 * @param RedDown 红色数据
 * @param GreUp 绿色数据
 * @param GreDown 绿色数据
 * @param Inversion 是否反转数据
 */
void Transmit_Data(unsigned char RedUp, unsigned char RedDown, unsigned char GreUp, unsigned char GreDown, unsigned char Inversion) // 双色板发送数据
{
    if (Inversion)
    {
        RedUp = ~RedUp;
        RedDown = ~RedDown;
        GreUp = ~GreUp;
        GreDown = ~GreDown;
    }

    // 位0 (最低位)
    RED_UP = (RedUp & 0x01) ? 1 : 0;
    RED_DOWN = (RedDown & 0x01) ? 1 : 0;
    GREEN_UP = (GreUp & 0x01) ? 1 : 0;
    GREEN_DOWN = (GreDown & 0x01) ? 1 : 0;
    CLK = 1;
    CLK = 0;

    // 位1
    RED_UP = (RedUp & 0x02) ? 1 : 0;
    RED_DOWN = (RedDown & 0x02) ? 1 : 0;
    GREEN_UP = (GreUp & 0x02) ? 1 : 0;
    GREEN_DOWN = (GreDown & 0x02) ? 1 : 0;
    CLK = 1;
    CLK = 0;

    // 位2
    RED_UP = (RedUp & 0x04) ? 1 : 0;
    RED_DOWN = (RedDown & 0x04) ? 1 : 0;
    GREEN_UP = (GreUp & 0x04) ? 1 : 0;
    GREEN_DOWN = (GreDown & 0x04) ? 1 : 0;
    CLK = 1;
    CLK = 0;

    // 位3
    RED_UP = (RedUp & 0x08) ? 1 : 0;
    RED_DOWN = (RedDown & 0x08) ? 1 : 0;
    GREEN_UP = (GreUp & 0x08) ? 1 : 0;
    GREEN_DOWN = (GreDown & 0x08) ? 1 : 0;
    CLK = 1;
    CLK = 0;

    // 位4
    RED_UP = (RedUp & 0x10) ? 1 : 0;
    RED_DOWN = (RedDown & 0x10) ? 1 : 0;
    GREEN_UP = (GreUp & 0x10) ? 1 : 0;
    GREEN_DOWN = (GreDown & 0x10) ? 1 : 0;
    CLK = 1;
    CLK = 0;

    // 位5
    RED_UP = (RedUp & 0x20) ? 1 : 0;
    RED_DOWN = (RedDown & 0x20) ? 1 : 0;
    GREEN_UP = (GreUp & 0x20) ? 1 : 0;
    GREEN_DOWN = (GreDown & 0x20) ? 1 : 0;
    CLK = 1;
    CLK = 0;

    // 位6
    RED_UP = (RedUp & 0x40) ? 1 : 0;
    RED_DOWN = (RedDown & 0x40) ? 1 : 0;
    GREEN_UP = (GreUp & 0x40) ? 1 : 0;
    GREEN_DOWN = (GreDown & 0x40) ? 1 : 0;
    CLK = 1;
    CLK = 0;

    // 位7 (最高位)
    RED_UP = (RedUp & 0x80) ? 1 : 0;
    RED_DOWN = (RedDown & 0x80) ? 1 : 0;
    GREEN_UP = (GreUp & 0x80) ? 1 : 0;
    GREEN_DOWN = (GreDown & 0x80) ? 1 : 0;
    CLK = 1;
    CLK = 0;
}

void LedDisplay(void)
{
    unsigned char dis_code[4];

    dis_NDot_Pro(Product_Code.value, dis_code, sizeof(dis_code), 4);

    /*确认是否处于“设置值”状态*/
    if (Set_Count == State_Set_Value)
    {
        dis_Set(Product_Code, dis_code);
    }

    for (row = 0; row < 16; row++)
    {
        EN = 1; // QA-QH口全部为 1

        STB = 0;

        Transmit_Data(Data[dis_code[0]][row], 0x00, Data[dis_code[0]][row], 0x00, 0);
        Transmit_Data(Data[dis_code[1]][row], 0x00, Data[dis_code[1]][row], 0x00, 0);
        Transmit_Data(Data[dis_code[2]][row], 0x00, Data[dis_code[2]][row], 0x00, 0);
        Transmit_Data(Data[dis_code[3]][row], 0x00, Data[dis_code[3]][row], 0x00, 0);

        Transmit_Data(Data[10][row], 0x00, Data[10][row], 0x00, 0);
        Transmit_Data(Data[10][row], 0x00, Data[10][row], 0x00, 0);
        Transmit_Data(Data[10][row], 0x00, Data[10][row], 0x00, 0);
        Transmit_Data(Data[10][row], 0x00, Data[10][row], 0x00, 0);

        STB = 1; // STB高低变化一次74hc595送到输出端输出 一个显示刷新周期必须在20毫秒之内，否者会闪动
        P0 = (P0 & 0XF0) | row;
        Delay100us();
        EN = 0; // 输出由输入控制
        Delay100us();
    }
}