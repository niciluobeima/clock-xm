#include "DS18B20.h"

sbit DQ = P2^3;
bit flag;

unsigned char ReadT_Time = 0;

int Temperature = 0,T_Offset=0;

//#ifndef STC12  
void Write_DS18B20(unsigned char dat);
//void Delay_OneWire(unsigned int t)  //STC89C52RC
//{
//	unsigned char i;
//	while(t--){
//		for(i=0;i<12;i++);
//		}
//}
//#else
void Delay_OneWire(unsigned int t)  //STC12C5260S2
{
	unsigned char i;
	while(t--){
		for(i=0;i<12;i++);
	}
}
//#endif

//DS18B20芯片初始化
bit Init_DS18B20(void)
{
	bit initflag = 0;
	DQ = 1;
	Delay_OneWire(12);
	DQ = 0;
	Delay_OneWire(80); 
	DQ = 1;
	Delay_OneWire(10); 
	initflag = DQ;    
	Delay_OneWire(5);
  
	return initflag;
}


//通过单总线向DS18B20写一个字节
void Write_DS18B20(unsigned char dat)
{
	unsigned char i;
	for(i=0;i<8;i++)
	{
		DQ = 0;
		DQ = dat&0x01;
		Delay_OneWire(5);
		DQ = 1;
		dat >>= 1;
	}
	Delay_OneWire(5);
}

//从DS18B20读取一个字节
unsigned char Read_DS18B20(void)
{
	unsigned char i;
	unsigned char dat;
  
	for(i=0;i<8;i++)
	{
		DQ = 0;
		dat >>= 1;
		DQ = 1;
		if(DQ)
		{
			dat |= 0x80;
		}	    
		Delay_OneWire(5);
	}
	return dat;
}
int Read_temperature(void)
{
	unsigned char low,high;
	int temp;
	TR0=0;
	Init_DS18B20();
	Write_DS18B20(0xCC);
	Write_DS18B20(0x44); //启动温度转换
	Delay_OneWire(200);
	Init_DS18B20();
	Write_DS18B20(0xCC);
	Write_DS18B20(0xBE); //读取寄存器
	low = Read_DS18B20(); //低字节
	high =Read_DS18B20(); //高字节
	TR0=1;
	temp=high;
	temp<<=8;
	temp=temp|low;
	if(high>=8)
	{
		temp=~temp+1;
		flag=1;
	}
	else
	{
		flag=0;
	}
	temp=temp*0.0625*10+0.5;
	return temp;
}

void ReadTemp_Pro()
{
	if(ReadT_Time>=80)
	{
		ReadT_Time = 0;
		//Temperature = Read_temperature();
		if(flag==1)
			Temperature = 0 - Read_temperature()+T_Offset;
		else
			Temperature = Read_temperature()+T_Offset;
		//Temperature+=T_Offset;
		if(Temperature<0)Temperature=0;
		if(Temperature>1200)Temperature=1200;
	}
}

