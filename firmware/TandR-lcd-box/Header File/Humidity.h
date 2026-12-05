#ifndef _STC_12C5A16_ADC_H
#define _STC_12C5A16_ADC_H

//#include <intrins.h>
#include "Pin.h"
/******************************************************************************************/
//以下选择 ADC 转换速率，只能选择其中一种
                        //            SPEED1 SPEED0  A/D转换所需时间
#define AD_SPEED   0x60 //  0110,0000   1      1   70 个时钟周期转换一次, 
                        //  CPU工作频率21MHz时 A/D转换速度约 300KHz
//#define AD_SPEED   0x40 //0100,0000   1      0     140 个时钟周期转换一次
//#define AD_SPEED   0x20 //0010,0000   0      1     280 个时钟周期转换一次
//#define AD_SPEED   0x00 //0000,0000   0      0     420 个时钟周期转换一次

/******************************************************************************************/

extern int ReadH_Time;
extern int Humidity,H_Offset;
extern void ReadH_Pro();

void Adc_Config(void);
unsigned int Get_AD_result(unsigned char channel);
int Get_Humidity(void);

#endif