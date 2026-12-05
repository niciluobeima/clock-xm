#include "USB_flash_disk.h"
#include <STRING.H>

/**
 * @brief 发送指令接口
 *
 * @param buf
 * @param length
 */
void usb_send_buf(unsigned char *buf, unsigned int length)
{
    Uart_Send_Buf(buf, length);
}

/**
 * @brief 校验计算
 *
 * @param strData
 * @param len
 * @return unsigned char
 */
unsigned char BCC(const char *strData, int len)
{
    int i = 0;
    char BCCsum = 0;
    for (i = 2; i < len; i++)
    {
        BCCsum ^= strData[i];
    }
    return ((unsigned char)BCCsum & 0xFE);
}

/**
 * @brief 向U盘写入数据
 *
 * @param file_name 文件名称
 * @param file_data 要写入的数据
 */
void usb_flash_disk_write(unsigned char *file_name, unsigned char *file_data)
{
    unsigned char i = 0;
    unsigned char buf[255];
    unsigned char BCC_num = 0;
    unsigned char buf_index = 0;
    unsigned char file_name_length = strlen(file_name);
    unsigned char file_data_length = strlen(file_data);

    buf[buf_index++] = 0x55;
    buf[buf_index++] = 0xAA;
    buf[buf_index++] = 0x01;

    buf[buf_index++] = file_data_length;
    buf[buf_index++] = file_name_length;

    for (i = 0; i < file_name_length; i++)
    {
        buf[buf_index++] = file_name[i];
    }

    for (i = 0; i < file_data_length; i++)
    {
        buf[buf_index++] = file_data[i];
    }

    BCC_num = BCC(buf, buf_index);

    buf[buf_index++] = BCC_num;

    buf[buf_index++] = 0xFF;
    buf[buf_index++] = 0xFF;

    usb_send_buf(buf, buf_index);
}

/*
 * sprintf(buf, "%ld.%ld",
 *         Temperature.value / 10,
 *         Temperature.value < 0 ? (-Temperature.value) % 10 : Temperature.value % 10);
 */
