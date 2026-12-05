#include "Uart.h"

sbit RS_4852 = P3 ^ 2; // 串口2，串口转485芯片状态切换引脚，置1：485发送使能；置0：485接收使能

bit Send_EN = 1; // 串口发送使能标志位

Serial Serial1 = {0, {0}, {0}, 0, 0, 0, 1};
Serial Serial2 = {0, {0}, {0}, 0, 0, 0, 2};

Modbus_Master_Info modbus_request = {
    0x02,
    0x03,
    0x0000,
    0x0002,
};

volatile unsigned char *tx1_ptr; // 发送指针
volatile unsigned char tx1_cnt;  // 发送计数
volatile bit tx1_busy = 0;       // 发送忙标志位

volatile unsigned char *tx2_ptr; // 发送指针
volatile unsigned char tx2_cnt;  // 发送计数
volatile bit tx2_busy = 0;       // 发送忙标志位

/**
 * @brief 串口通信初始化
 *
 */
void Serial_Init(void)
{
    SCON = 0x50; // 工作方式1,8位UART，波特率可变，允许接收
    TMOD |= 0x20;
    TH1 = 256 - (FOSC / 32 / BAUD / 12);
    TL1 = TH1;
    TR1 = 1;
    ES = 1; // 开串口1中断

    AUXR = AUXR | 0x14;
    S2CON = 0x50;
    BRT = 256 - (FOSC / 32 / BAUD);
    IPH = 0x10;
    IP = 0x10;
    IPH2 = 0x00;
    IP2 = 0x00;
    IE2 = 0x01; // 开串口2中断，允许接收数据
    EA = 1;

    RS_4852 = 0;
}

/**
 * @brief 串口1发送字节（阻塞，等待发送完成）
 *
 * @param Send 字节
 */
void Uart_Send(unsigned char Send)
{
    static unsigned char temp;
    temp = Send;
    Uart_Send_Buf(&temp, 1);
}

/**
 * @brief 串口1发送数组（阻塞，等待发送完成，供 QY/USB 等需要阻塞语义的模块使用）
 *
 * @param Send_Buff 要发送的数据
 * @param Buff_Length 数据长度
 */
void Uart_Send_Buf(unsigned char *Send_Buff, unsigned int Buff_Length)
{
    while (tx1_busy) // 等待上一次发送完成
        ;
    Uart_Send_Buf_NB(Send_Buff, Buff_Length);
    while (tx1_busy) // 等待本次发送完成，保持阻塞语义
        ;
}

/**
 * @brief 串口1非阻塞发送数组（中断驱动，立即返回，不阻塞主循环）
 *
 * @param Send_Buff 要发送的数据（发送期间不可修改/覆盖）
 * @param Buff_Length 数据长度
 */
void Uart_Send_Buf_NB(unsigned char *Send_Buff, unsigned int Buff_Length)
{
    if (tx1_busy || Buff_Length == 0) // 忙或空数据则跳过
        return;

    tx1_ptr = Send_Buff;
    tx1_cnt = Buff_Length;
    tx1_busy = 1;

    SBUF = *tx1_ptr++; // 发送首字节，后续字节由串口1中断 TI 驱动
    tx1_cnt--;
}

/**
 * @brief 串口2发送字节（阻塞，等待发送完成）
 *
 * @param Send 字节
 */
void Uart2_Send(unsigned char Send)
{
    static unsigned char temp;
    temp = Send;
    Uart2_Send_Buf(&temp, 1);
}

/**
 * @brief 串口2发送数组（阻塞，等待发送完成，供需要阻塞语义的模块使用）
 *
 * @param Send_Buff 要发送的数据
 * @param Buff_Length 数据长度
 */
void Uart2_Send_Buf(unsigned char *Send_Buff, unsigned int Buff_Length)
{
    while (tx2_busy)
        ;
    Uart2_Send_Buf_NB(Send_Buff, Buff_Length);
    while (tx2_busy)
        ;
}

/**
 * @brief 串口2非阻塞发送数组（中断驱动，485 收发方向自动切换）
 *
 * @param Send_Buff 要发送的数据（发送期间不可修改/覆盖）
 * @param Buff_Length 数据长度
 */
void Uart2_Send_Buf_NB(unsigned char *Send_Buff, unsigned int Buff_Length)
{
    if (tx2_busy || Buff_Length == 0)
        return;

    tx2_ptr = Send_Buff;
    tx2_cnt = Buff_Length;
    tx2_busy = 1;

    RS_4852 = 1;        // 485 发送使能
    S2BUF = *tx2_ptr++; // 发送首字节，后续字节由串口2中断 TI 驱动
    tx2_cnt--;
}

/**
 * @brief modbus主机查询
 *
 * @param modbus_request
 * @param serial
 */
void Modbus_Master_RTU_Ask_Function(Modbus_Master_Info *modbus_request, Serial *serial)
{
    unsigned int crc;

    serial->Tx_Index = 0;

    serial->Tx_Buf[serial->Tx_Index++] = modbus_request->id;
    serial->Tx_Buf[serial->Tx_Index++] = modbus_request->function_code;
    serial->Tx_Buf[serial->Tx_Index++] = (modbus_request->address >> 8) & 0xFF;
    serial->Tx_Buf[serial->Tx_Index++] = modbus_request->address & 0xFF;
    serial->Tx_Buf[serial->Tx_Index++] = (modbus_request->length >> 8) & 0xFF;
    serial->Tx_Buf[serial->Tx_Index++] = modbus_request->length & 0xFF;

    crc = Crc_16(serial->Tx_Buf, 6);                          // 只计算一次
    serial->Tx_Buf[serial->Tx_Index++] = crc & 0xFF;          // CRC 低字节在前
    serial->Tx_Buf[serial->Tx_Index++] = (crc >> 8) & 0xFF;   // CRC 高字节在后

    serial->Rx_Index = 0;
    serial->Rx_timeout = 0;
    serial->Rx_Enable = 1;

    /* 非阻塞中断发送，避免阻塞发送 while(!TI) 阻塞主循环 */
    if (serial->Serial_port_number == 1)
    {
        Uart_Send_Buf_NB(serial->Tx_Buf, (unsigned char)serial->Tx_Index);
    }
    else
    {
        Uart2_Send_Buf_NB(serial->Tx_Buf, (unsigned char)serial->Tx_Index);
    }

    serial->Tx_Index = 0;
}

/**
 * @brief CRC校验码计算
 *
 * @param pBuf
 * @param num
 * @return unsigned short int
 */
unsigned int Crc_16(unsigned char *pBuf, unsigned char num)
{
    unsigned char i, j;
    unsigned int wCrc = 0xFFFF;

    for (i = 0; i < num; i++)
    {
        wCrc ^= (uint)(pBuf[i]);
        for (j = 0; j < 8; j++)
        {
            if (wCrc & 1)
            {
                wCrc >>= 1;
                wCrc ^= 0xA001;
            }
            else
            {
                wCrc >>= 1;
            }
        }
    }
    return wCrc;
}

/**
 * @brief modbus读取寄存器处理函数（LES10温湿度模块）
 *
 * @param serial
 * @param modbus_request
 *
 * 响应帧：地址 功能码 字节数 温度高 温度低 湿度高 湿度低 CRC低 CRC高
 * 温度/湿度为16位有符号数（负数补码），0.1分辨率；0x7FFF表示传感器损坏，保持上次有效值
 */
void Modbus_Read_Registers_Handle(Serial *serial, Modbus_Master_Info *modbus_request)
{
    unsigned int Crc_Value = 0;
    unsigned int Crc_ReceiveValue = 0;
    unsigned char length = serial->Rx_Index;
    unsigned long copy = 0;
    int value_raw = 0;

    if (length > (modbus_request->length * 2 + 5))
    {
        goto over;
    }
    else if (length < (modbus_request->length * 2 + 5))
    {
        if (serial->Rx_timeout > 30)
        {
            goto over;
        }

        return;
    }

    if (serial->Rx_Buf[0] != modbus_request->id)
    {
        goto over;
    }

    if (serial->Rx_Buf[1] != modbus_request->function_code)
    {
        goto over;
    }

    if (serial->Rx_Buf[2] != (modbus_request->length * 2))
    {
        goto over;
    }

    Crc_Value = Crc_16(serial->Rx_Buf, (modbus_request->length * 2 + 3));
    Crc_ReceiveValue = ((unsigned int)serial->Rx_Buf[modbus_request->length * 2 + 4] << 8) | serial->Rx_Buf[modbus_request->length * 2 + 3];

    if (Crc_Value != Crc_ReceiveValue)
    {
        goto over;
    }

    serial->Rx_Enable = 0; // 关闭接收

    /*解析温度值（16位有符号，0.1分辨率）*/
    copy = 0;
    copy = serial->Rx_Buf[5];
    copy = (copy << 8) | serial->Rx_Buf[6];

    if (copy != 0x7FFF) // 传感器损坏时保持上次有效值
    {
        value_raw = (int)copy; // 负数以补码表示

        Temperature.value = value_raw;
        Temperature.value += Temperature.offsets.value;
        Constrain_SensorData(&Temperature);
    }

    /*解析湿度值（16位有符号，0.1分辨率）*/
    copy = 0;
    copy = serial->Rx_Buf[3];
    copy = (copy << 8) | serial->Rx_Buf[4];

    if (copy != 0x7FFF) // 传感器损坏时保持上次有效值
    {
        value_raw = (int)copy; // 负数以补码表示

        Humidity.value = value_raw;
        Humidity.value += Humidity.offsets.value;
        Constrain_SensorData(&Humidity);
    }

over:
    serial->Rx_timeout = 0; // 接收超时计数器归0
    serial->Rx_Enable = 0;  // 关闭接收
    serial->Rx_Index = 0;   // 缓冲区指针归0
}

/**
 * @brief 串口1中断处理函数
 *
 */
void UART_Receive_Interr(void) interrupt 4
{
    if (RI == 1) // 接收中断
    {
        RI = 0;

        if (Serial1.Rx_Enable == 1)
        {
            Serial1.Rx_Buf[Serial1.Rx_Index++] = SBUF;
            Serial1.Rx_timeout = 0;
        }
    }

    if (TI == 1) // 发送完成中断
    {
        TI = 0;

        if (tx1_cnt > 0)
        {
            SBUF = *tx1_ptr++;
            tx1_cnt--;
        }
        else
        {
            tx1_busy = 0;
        }
    }
}

/**
 * @brief 串口2中断处理函数
 *
 */
void UART2_Receive_Interr(void) interrupt 8
{
    if (S2CON & 0x01) // 接收中断
    {
        S2CON &= ~0x01;

        if (Serial2.Rx_Enable == 1)
        {
            Serial2.Rx_Buf[Serial2.Rx_Index++] = S2BUF;
            Serial2.Rx_timeout = 0;
        }
    }

    if (S2CON & 0x02) // 发送完成中断
    {
        S2CON &= ~0x02;

        if (tx2_cnt > 0)
        {
            S2BUF = *tx2_ptr++;
            tx2_cnt--;
        }
        else
        {
            tx2_busy = 0;
            RS_4852 = 0; // 发送完毕，485 切回接收
        }
    }
}

/**
 * @brief 定时向温湿度模块（串口2/485）发送查询，并发送JSON报文（串口1）
 *
 */
void Communication_Pro(void)
{
    if (Send_EN == 1)
    {
        Send_EN = 0;

        Modbus_Master_RTU_Ask_Function(&modbus_request, &Serial2);
    }

    if (Report_Flag > 0)
    {
        Report_Flag = 0;
        Sensor_Report(Temperature, Humidity);
    }
}

/**
 * @brief 对串口1接收的数据进行处理 须放入主函数中
 *
 */
void Uart_Receive_Handle(void)
{
}

/**
 * @brief 对串口2接收的数据进行处理 须放入主函数中
 *
 */
void Uart2_Receive_Handle(void)
{
    Modbus_Read_Registers_Handle(&Serial2, &modbus_request);
}
