#include "PCA.h"

unsigned int PCA_CountValue = 0;

/* 上报周期（秒）：1 秒 = 实时上报；注意历史表每天 86400 条/盒，长期跑建议 10~30 秒 */
#define REPORT_INTERVAL_SEC 1

/* 首条上报延迟：周期短时无意义（数据 1 秒内即有），设为 0 = 上电约 1 秒发第一条 */
#define REPORT_FIRST_DELAY_SEC 0

/* 初始值 = 周期 - 首次延迟：REPORT_FIRST_DELAY_SEC 必须 <= REPORT_INTERVAL_SEC，否则 unsigned 下溢 */
static unsigned int Report_Counter = REPORT_INTERVAL_SEC - REPORT_FIRST_DELAY_SEC;

/**
 * 定时中断初始化
 */
void PCA_Init(void)
{
    CCON = 0; // Initial PCA control register
              // PCA timer stop running
              // Clear CF  flag
              // Clear all module interrupt flag
    CL = 0;   // Reset PCA base timer
    CH = 0;
    CMOD = 0x00; // Set PCA timer clock source as Fosc/12

    PCA_CountValue = PCA_T; // Disable PCA timer overflow interrupt
    CCAP0L = PCA_CountValue;
    CCAP0H = PCA_CountValue >> 8; // Initial PCA module-0
    CCAPM0 = 0x49;                // PCA module-0 work in 16-bit timer mode and enable PCA interrupt

    CR = 1; // PCA timer start run
    EA = 1;
}

/**
 * 定时中断处理函数
 */
void PCA_isr(void) interrupt 7
{
    CCF0 = 0; // Clear interrupt flag
    CCAP0L = PCA_CountValue;
    CCAP0H = PCA_CountValue >> 8; // Update compare value
    PCA_CountValue += PCA_T;

    PCA_Counter++;

#ifdef _Key_SCAN_H_
    Key_Pro();
#endif

#ifdef _UART_H_
    if (Serial1.Rx_Enable)
    {
        Serial1.Rx_timeout += 1;
    }

    if (Serial2.Rx_Enable)
    {
        Serial2.Rx_timeout += 1;
    }
#endif

    if (PCA_Counter >= 40)
    {
        PCA_Counter = 0;

#ifdef _UART_H_
        Send_EN = 1;
#endif

        if (Set_Count != State_Normal)
        {
            IR_Time++;
        }
    }

    // 上报计数放在半秒拍（PCA_Counter==20），与 Modbus 查询（40 拍）错开 500ms：
    // 避免串口2 的 Modbus 响应接收中断与串口1 的上报发送竞争，
    // 导致字节间隔偶发拉长、USR-M0 打包超时拆包
    if (PCA_Counter == 20)
    {
        Report_Counter++;
        if (Report_Counter >= REPORT_INTERVAL_SEC)
        {
            Report_Counter = 0;
            Report_Flag++;
        }
    }

    Blink_Counter++;
    if (Blink_Counter >= 40)
    {
        Blink_Counter = 0;
    }
}