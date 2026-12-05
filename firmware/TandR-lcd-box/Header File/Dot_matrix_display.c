#include "Dot_matrix_display.h"
#include <string.h>
#include <stdio.h>

unsigned char scroll_buffer[LED_NUM][16] = {0};
unsigned int update_time = 0;

code char *CHINESE_CHAR_TABLE[] = {
    "温", // 索引0
    "湿", // 索引1
    "度", // 索引2
    NULL  // 结束标记
};

/**
 * @brief 通用按列右移1位函数
 *
 * @param buf 二维数组指针
 * @param rows 行数
 * @param cols 列数
 */
void rotate2DColumnRight1Bit_Generic(unsigned char *buf, int rows, int cols)
{
    unsigned char col, row;

    // 处理每一列
    for (col = 0; col < cols; col++)
    {
        // 保存最后一行的最低位
        unsigned char last_carry = buf[(rows - 1) * cols + col] & 0x01;

        // 从最后一行向上处理
        for (row = rows - 1; row > 0; row--)
        {
            // 获取上一行的最低位
            unsigned char prev_carry = buf[(row - 1) * cols + col] & 0x01;
            // 右移1位，并用上一行的最低位补充最高位
            buf[row * cols + col] = (buf[row * cols + col] >> 1) | (prev_carry << 7);
        }

        // 处理第一行
        buf[col] = (buf[col] >> 1) | (last_carry << 7);
    }
}

/**
 * @brief 查找中文字符的索引
 *
 * @param name 中文字符名称，如"温"
 * @return int 字库索引，-1表示未找到
 */
int find_chinese_index(const char *name)
{
    int i = 0;

    for (i = 0; CHINESE_CHAR_TABLE[i] != NULL; i++)
    {
        if (strcmp(CHINESE_CHAR_TABLE[i], name) == 0)
        {
            return i;
        }
    }

    return -1;
}

/**
 * @brief 写入中文字符串
 *
 * @param buffer 滚动缓冲区
 * @param start_pos_right 从右边开始的起始位置
 * @param names 中文字符名称数组
 * @param count 字符数量
 */
void write_chinese_string_reverse(unsigned char buffer[][16], int start_pos_right, const char *names[], int count)
{
    int i = 0;

    for (i = 0; i < count; i++)
    {
        int char_index = find_chinese_index(names[i]);
        if (char_index != -1)
        {
            int buffer_pos = start_pos_right - (i * 2) - 1; // 从右向左

            // 写入字符数据
            memcpy(buffer[buffer_pos], Led_Chinese_16x16[char_index * 2 + 1], 16);
            memcpy(buffer[buffer_pos + 1], Led_Chinese_16x16[char_index * 2], 16);
        }
    }
}

/**
 * @brief 向指定位置写入ASCII字符
 *
 * @param buffer 滚动缓冲区
 * @param buffer_pos 缓冲区位置
 * @param ch ASCII字符
 */
void put_ascii_char(unsigned char buffer[][16], int buffer_pos, char ch)
{
    int index = ch - ' '; // ASCII字符索引

    if (index >= 0 && index <= 94)
    {
        memcpy(buffer[buffer_pos], Led_ASCII_8x16[index], 16);
    }
}

/**
 * @brief 向指定位置写入ASCII字符串（从右向左）
 *
 * @param buffer 滚动缓冲区
 * @param start_pos_right 缓冲区起始位置（从右向左）
 * @param str ASCII字符串
 */
void put_string_reverse(unsigned char buffer[][16], int start_pos_right, const char *str)
{
    int i;
    int len = strlen(str);

    // 从右向左放置
    for (i = 0; i < len; i++)
    {
        int buffer_pos = start_pos_right - i; // 递减位置
        if (buffer_pos >= 0)
        {
            int index = str[i] - ' ';
            if (index >= 0 && index <= 94)
            {
                memcpy(buffer[buffer_pos], Led_ASCII_8x16[index], 16);
            }
        }
    }
}

/**
 * @brief 初始化LED显示卡
 *
 */
void Led_Init(void)
{
    unsigned char i, n;
    char *temp[2] = {"温", "度"};
    char *humi[2] = {"湿", "度"};

    P0M0 = 0x0F;
    P0M1 = 0x00;

    EN = 0;
    RED_UP = 0;
    RED_DOWN = 0;
    GREEN_UP = 0;
    GREEN_DOWN = 0;

    for (i = 0; i < LED_NUM; i++)
    {
        for (n = 0; n < 16; n++)
        {
            scroll_buffer[i][n] = 0xFF;
        }
    }

    write_chinese_string_reverse(scroll_buffer, LED_NUM - 1, temp, 2);
    put_string_reverse(scroll_buffer, LED_NUM - 3, "26.6");
}

/**
 * @brief 双色板发送数据
 *
 * @param RedUp 红色上半部分数据
 * @param GreUp 绿色上半部分数据
 * @param RedDown 红色下半部分数据
 * @param GreDown 绿色下半部分数据
 */
void Transmit_Data(unsigned char RedUp, unsigned char GreUp, unsigned char RedDown, unsigned char GreDown)
{
    static unsigned char i;

    for (i = 0; i < 8; i++)
    {
        RedUp >>= 1;
        RED_UP = ~CY;
        RedDown >>= 1;
        RED_DOWN = ~CY;
        GreUp >>= 1;
        GREEN_UP = ~CY;
        GreDown >>= 1;
        GREEN_DOWN = ~CY;

        CLK = 1;
        CLK = 0;
    }
}

/**
 * @brief 显示LED
 *
 */
void Display_LED(void)
{
    unsigned char i, n;

    for (n = 0; n < 16; n++)
    {
        STB = 0;

        for (i = 9; i > 0; i--)
        {
            Transmit_Data(scroll_buffer[i - 1][n], 0x00, 0x00, 0x00);
        }

        EN = 1;  // QA-QH口全部为 1
        STB = 1; // STB高低变化一次74hc595送到输出端输出 一个显示刷新周期必须在20毫秒之内，否者会闪动
        P0 = (P0 & 0XF0) | n;
        EN = 0; // 输出由输入控制
    }
}

/**
 * @brief 更新缓冲区
 *
 */
void buf_update(void)
{
    if (update_time >= 3)
    {
        update_time = 0;
    }
}
