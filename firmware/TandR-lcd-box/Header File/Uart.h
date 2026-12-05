#ifndef _UART_H_
#define _UART_H_

#include "Pin.h"

#define FOSC 11059200 // 晶振频率
#define BAUD 9600     // 波特率

#define RX_BUF_LENGTH 30 // 接收缓冲区长度
#define TX_BUF_LENGTH 30 // 发送缓冲区长度

typedef struct
{
    unsigned char id;            // 查询的从机ID
    unsigned char function_code; // 查询功能码
    unsigned int address;        // 查询起始地址
    unsigned int length;         // 查询的寄存器个数
} Modbus_Master_Info;

typedef struct
{
    unsigned char Rx_Enable;             // 接收使能
    unsigned char Rx_Buf[RX_BUF_LENGTH]; // 接收缓冲区
    unsigned char Tx_Buf[TX_BUF_LENGTH]; // 发送缓冲区
    unsigned int Rx_Index;               // 接收缓冲区指针
    unsigned int Tx_Index;               // 发送缓冲区指针
    unsigned int Rx_timeout;             // 超时计数器
    unsigned int Serial_port_number;     // 串口号
} Serial;

extern bit Send_EN;
extern Serial Serial1;
extern Serial Serial2;

extern unsigned int Crc_16(unsigned char *pBuf, unsigned char num);
extern void Serial_Init(void);
extern void Uart_Send(unsigned char Send);
extern void Uart_Send_Buf(unsigned char *Send_Buff, unsigned int Buff_Length);
extern void Uart2_Send(unsigned char Send);
extern void Uart2_Send_Buf(unsigned char *Send_Buff, unsigned int Buff_Length);
extern void Uart_Send_Buf_NB(unsigned char *Send_Buff, unsigned int Buff_Length);
extern void Uart2_Send_Buf_NB(unsigned char *Send_Buff, unsigned int Buff_Length);

extern void Uart_Receive_Handle(void);
extern void Uart2_Receive_Handle(void);

extern void Communication_Pro();

#endif