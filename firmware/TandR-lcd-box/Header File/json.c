#include "json.h"
#include <STRING.H>
#include <STDIO.H>
#include <STDLIB.H>

// 上报发送标志
uchar Report_Flag = 0;

/**注意：
 * 1. 键值对中的值只能是数字或字符串，不能是其他类型。
 * 2. 键值对中的数字值只能是整数或浮点数，不能是科学计数法。
 * 3. 键值对中的值不能包含空格。
 * 4. JSON_BUF_SIZE 为JSON报文缓冲区大小，建议根据实际情况设置。
 */

/**
 * @brief JSON解析 查找值(数字)
 *
 * @param buf JSON报文
 * @param key 键 如："time"
 * @param value 值指针
 * @return char 0:查找失败 1:查找成功
 */
char find_value_number(unsigned char *buf, unsigned char *key, unsigned long *value)
{
    unsigned char key_length = strlen(key); // 键长度
    char buf_copy[JSON_BUF_SIZE];           // 缓冲区
    char *value_index;                      // 值地址
    char *key_index;                        // 键地址
    char *comma_index;                      // 逗号地址
    char *brace_index;                      // 大括号地址
    char *point_index;                      // 小数点地址
    long value_long_copy = 0;               // 临时传输变量(长整型)
    float value_float_copy = 0;             // 临时传输变量(单精度浮点型)

    memset(buf_copy, '\0', JSON_BUF_SIZE); // 格式化缓冲区
    strncpy(buf_copy, buf, JSON_BUF_SIZE); // 复制报文

    key_index = strstr(buf_copy, key); // 查找键地址

    /* 确认键是否匹配 */
    if ((key_index > 0) &&
        (*(key_index - 1) == '"') &&
        (*(key_index + key_length) == '"'))
    {
        value_index = key_index + key_length + 2; // 确认值地址

        comma_index = strchr(value_index, ','); // 查找逗号地址
        brace_index = strchr(value_index, '}'); // 查找大括号地址

        /* 确认值是否匹配 */
        if (comma_index > 0)
        {
            comma_index[0] = '\0'; // 截断逗号之前的字符串

            point_index = strchr(value_index, '.'); // 查找小数点地址

            /* 确认值是否匹配 */
            if (point_index > 0)
            {
                value_float_copy = atof(value_index); // 转换为单精度浮点型

                *value = *(unsigned long *)(&value_float_copy); // 转换为无符号长整型
            }
            else
            {
                value_long_copy = atol(value_index); // 转换为长整型

                *value = *(unsigned long *)(&value_long_copy); // 转换为无符号长整型
            }

            return 1; // 查找成功
        }

        /* 确认值是否匹配 */
        if (brace_index > 0)
        {
            brace_index[0] = '\0'; // 截断大括号之前的字符串

            point_index = strchr(value_index, '.'); // 查找小数点地址

            /* 确认值是否匹配 */
            if (point_index > 0)
            {
                value_float_copy = atof(value_index); // 转换为单精度浮点型

                *value = *(unsigned long *)(&value_float_copy);
            }
            else
            {
                value_long_copy = atol(value_index); // 转换为长整型

                *value = *(unsigned long *)(&value_long_copy);
            }

            return 1; // 查找成功
        }

        return 0; // 查找失败
    }
    else
    {
        return 0; // 查找失败
    }
}

/**
 * @brief JSON解析 查找值(字符串)
 *
 * @param buf JSON报文
 * @param key 键
 * @param value 值
 * @return char 0:查找失败 1:查找成功
 */
char find_value_string(unsigned char *buf, unsigned char *key, unsigned char *value)
{
    unsigned char key_length = strlen(key); // 键长度
    char buf_copy[JSON_BUF_SIZE];           // 缓冲区
    char *value_index;                      // 值地址
    char *key_index;                        // 键地址
    char *quotation_index;                  // 引号地址

    memset(buf_copy, '\0', JSON_BUF_SIZE); // 格式化缓冲区
    strncpy(buf_copy, buf, JSON_BUF_SIZE); // 复制报文

    key_index = strstr(buf_copy, key); // 查找键地址

    /* 确认键地址 */
    if ((key_index > 0) &&
        (*(key_index - 1) == '"') &&
        (*(key_index + key_length) == '"'))
    {
        value_index = key_index + key_length + 3; // 确认值地址

        quotation_index = strchr(value_index, '"'); // 查找引号地址

        /* 确认引号地址 */
        if (quotation_index > 0)
        {
            quotation_index[0] = '\0'; // 截断字符串

            strncpy(value, value_index, quotation_index - value_index + 1); // 复制值

            return 1; // 查找成功
        }

        return 0; // 查找失败
    }
    else
    {
        return 0; // 查找失败
    }
}

/**
 * @brief 将数字拼接成字符串，带小数位与符号
 *
 * @param buffer 字符串缓冲区
 * @param num 数字
 * @param decimal_places 小数位数
 */
void Concatenate_Numbers(char *buffer, long num, char decimal_places)
{
    unsigned long scale = Simple_Pow(10, decimal_places);
    unsigned long abs_num = (num < 0) ? (unsigned long)(-(num + 1)) + 1UL : (unsigned long)num;
    unsigned long integer_part = abs_num / scale;
    unsigned long fractional_part = abs_num % scale;

    if (decimal_places == 1)
        sprintf(buffer + strlen(buffer), "%s%lu.%01lu", (num < 0) ? "-" : "", integer_part, fractional_part);
    else if (decimal_places == 2)
        sprintf(buffer + strlen(buffer), "%s%lu.%02lu", (num < 0) ? "-" : "", integer_part, fractional_part);
    else
        sprintf(buffer + strlen(buffer), "%s%lu", (num < 0) ? "-" : "", integer_part);
}

/**
 * @brief 发送温湿度上报报文（支持 GET / POST 两种方式，由 USE_HTTP_GET 切换）
 *
 * @param Tem 温度值
 * @param Hum 湿度值
 *
 * 配合 USR-M0 模块 HTTPD Client 模式，MCU 只发数据体，模块自动拼 HTTP 请求：
 * GET 模式（USE_HTTP_GET=1）：发 query 参数串 temperature=xx.x&humidity=xx.x
 * POST 模式（USE_HTTP_GET=0）：发 JSON body {"temperature": "xx.x", "humidity": "xx.x"}
 */
void Sensor_Report(SensorData Tem, SensorData Hum)
{
    static xdata unsigned char Send_Data[JSON_BUF_SIZE] = {0};

    // 清空发送缓冲区
    memset(Send_Data, '\0', sizeof(Send_Data));

#if USE_HTTP_GET
    // 温度参数（1位小数，带符号）
    sprintf(Send_Data, "temperature=");
    Concatenate_Numbers(Send_Data, Tem.value, 1);

    // 湿度参数
    sprintf(Send_Data + strlen(Send_Data), "&humidity=");
    Concatenate_Numbers(Send_Data, Hum.value, 1);
#else
    // JSON 起始（凭证走 HTTP Header，由 M0 自定义 Header 带上；body 只放温湿度，
    // 30 字节内，不会触发 M0 打包长度拆包）
    sprintf(Send_Data, "{\"temp\":");

    // 温度值（1位小数，带符号，数字类型）
    Concatenate_Numbers(Send_Data, Tem.value, 1);

    // 湿度键
    sprintf(Send_Data + strlen(Send_Data), ",\"humidity\":");

    // 湿度值（1位小数，带符号，数字类型）
    Concatenate_Numbers(Send_Data, Hum.value, 1);

    // JSON 结束
    sprintf(Send_Data + strlen(Send_Data), "}");
#endif

    // 非阻塞中断发送，不阻塞主循环
    Uart_Send_Buf_NB(Send_Data, strlen(Send_Data));
}
