#include "Humidity.h"
 
static void delay(unsigned char delay_time);

int Humidity = 0,H_Offset = 0;

int ReadH_Time = 0;

void delay(unsigned char delay_time)        // 延时函数
{
    unsigned int n;
    while(delay_time--) 
    { 
        n = 6000;
        while(--n);
    }
}
/***********************************************************************************/
//	函数名称：Adc_Config(void)
//	输入参数：无
//	返回值：无
//	功能：配置模拟量采集通道
// 	作者：jun

/***********************************************************************************/
void Adc_Config(void)
{
	P1ASF = 0x02;
	AUXR1 |= 0x04;                  //0000,0001, 令 ADRJ=1

  ADC_CONTR |= 0x80;              //1000,0000 打开 A/D 转换电源
}

/***********************************************************************************/
//	函数名称：Get_AD_result(unsigned char channel)
//	输入参数：模拟量采集通道（从P1端口0到端口7）
//	返回值：模拟电压转换的数字量
//	功能：获取相应通道转的模拟量的值
// 	作者：jun
/***********************************************************************************/
unsigned int Get_AD_result(unsigned char channel)
{
	  unsigned int temp;
    unsigned char AD_finished=0;            //存储 A/D 转换标志

    ADC_RES = 0;
    ADC_RESL = 0;

    channel &= 0x07;                //0000,0111 清0高5位
    ADC_CONTR = AD_SPEED;
    _nop_();
    ADC_CONTR |= channel;           //选择 A/D 当前通道
    _nop_();
    ADC_CONTR |= 0x80;              //启动 A/D 电源
    delay(1);                       //使输入电压达到稳定
    ADC_CONTR |= 0x08;              //0000,1000 令 ADCS = 1, 启动A/D转换, 
    AD_finished = 0;
    while (AD_finished ==0 )        //等待A/D转换结束
    {
        AD_finished = (ADC_CONTR & 0x10); //0001,0000 测试A/D转换结束否
    }
    ADC_CONTR &= 0xE7;              //1111,0111 清 ADC_FLAG 位, 关闭A/D转换, 
		temp=ADC_RES;
		temp=temp<<8;
		temp=temp|ADC_RESL;
    return temp;               //返回 A/D 转换结果
}

/***********************************************************************************/
//	函数名称： Get_Humidity(void)
//	输入参数：空
//	返回值：湿度 （00.0%保留一位小数）
//	功能：获取湿度
// 	作者：jun	 
/***********************************************************************************/
int Get_Humidity(void)
{
	unsigned int  adc_value[20];
	unsigned char i;
	long value=0;
	int temp;
	for(i=0;i<20;i++)
	{
		adc_value[i]=Get_AD_result(1);
		value=value+adc_value[i];
	}
	value=value/20;
	temp=(value*5.0/1024/5.0-0.1515)/0.000636;
	return temp;
}

void ReadH_Pro()
{		
	if(ReadH_Time>=80)
	{
		ReadH_Time = 0;
		Humidity = Get_Humidity()+H_Offset;
	}
}


