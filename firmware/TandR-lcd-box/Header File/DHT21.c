//CPU  STC12C5A16S2
//FOSC 11.0592

#include "DHT21.h"

int Temperature,Humidity;
int T_Offset=0,H_Offset=0;
int T_Up=0,T_Down=0,H_Up=0,H_Down=0;
unsigned char ReadTandHu_Time;
unsigned char dis_TandHu[6];

unsigned char Sensor_ErrorFlag;		//读取传感器错误标志
unsigned char Sensor_AnswerFlag;	//收到起始标志位
unsigned int  Sys_CNT;
unsigned char  U8temp;
unsigned char  U8T_data_H,U8T_data_L,U8RH_data_H,U8RH_data_L,U8checkdata;
unsigned char  U8T_data_H_temp,U8T_data_L_temp,U8RH_data_H_temp,U8RH_data_L_temp,U8checkdata_temp;
unsigned int   temp_c,RH_c;  

void delay2ms(void)   //误差 -0.217013888889us
{
  unsigned char a,b,c;
  for(c=1;c>0;c--)
    for(b=170;b>0;b--)
      for(a=31;a>0;a--);
}

void delay30us(void)   //误差 -0.703125us
{
  unsigned char a,b;
  for(b=3;b>0;b--)
    for(a=25;a>0;a--);
  _nop_();  //if Keil,require use intrins.h
}

/*******************读传感器发送的单个字节*************************/
unsigned char Read_SensorData(void)
{
	unsigned char i,cnt;
	unsigned char buffer,tmp;
	buffer = 0;
	for(i=0;i<8;i++)
	{
		cnt=0;
		while(!Temperature_Humidity)	//检测上次低电平是否结束
		{
		  if(++cnt >= 300)
			  break;
		}
		//延时Min=26us Max50us 跳过数据"0" 的高电平
    	delay30us();  		
		//判断传感器发送数据位
		tmp =0;
		if(Temperature_Humidity)	 
			tmp = 1;
		cnt =0;
		while(Temperature_Humidity)		//等待高电平 结束
		{
		  if(++cnt >= 200)
			  break;
		}
		buffer <<=1;
		buffer |= tmp;	
	}
	return buffer;
}

/******************功能： 读传感器**************************/
unsigned char Read_Sensor(void)
{
	Temperature_Humidity = 0;
	delay2ms();  //延时2Ms  主机拉低(Min=800US Max=20Ms)  	
	Temperature_Humidity = 1;
	delay30us();//延时30us	 释放总线 延时(Min=30us Max=50us)
	Temperature_Humidity = 1;  //主机设为输入 判断传感器响应信号
	Sensor_AnswerFlag = 0;  // 传感器响应标志	 
	//判断从机是否有低电平响应信号 如不响应则跳出，响应则向下运行	  
	if(Temperature_Humidity ==0)
	{
		Sensor_AnswerFlag = 1;//收到起始信号
		Sys_CNT = 0;
		//判断从机是否发出 80us 的低电平响应信号是否结束	 
		while((!Temperature_Humidity))
		{
			if(++Sys_CNT>300) //防止进入死循环
			{
				Sensor_ErrorFlag = 1;
				return 0;
			} 
		}
		Sys_CNT = 0;
		//判断从机是否发出 80us 的高电平，如发出则进入数据接收状态
		while((Temperature_Humidity))
		{
			if(++Sys_CNT>300) //防止进入死循环
			{
				Sensor_ErrorFlag = 1;
				return 0;
			} 
		} 		 
		// 数据接收	传感器共发送40位数据 
		// 即5个字节 高位先送  5个字节分别为湿度高位 湿度低位 温度高位 温度低位 校验和
		// 校验和为：湿度高位+湿度低位+温度高位+温度低位	  		 
		U8RH_data_H_temp=Read_SensorData();	
		U8RH_data_L_temp=Read_SensorData();
		U8T_data_H_temp=Read_SensorData();	 
		U8T_data_L_temp=Read_SensorData();	
		U8checkdata_temp=Read_SensorData();
		//数据校验 
		U8temp=(U8T_data_H_temp+U8T_data_L_temp+U8RH_data_H_temp+U8RH_data_L_temp);
		if(U8temp==U8checkdata_temp)
		{
			U8RH_data_H=U8RH_data_H_temp;
			U8RH_data_L=U8RH_data_L_temp;
			U8T_data_H=U8T_data_H_temp;
			U8T_data_L=U8T_data_L_temp;
			U8checkdata=U8checkdata_temp;
		}
		Humidity=U8RH_data_H;
		Humidity<<=8;
		Humidity|=U8RH_data_L;
		Temperature=U8T_data_H;
		Temperature<<=8;
		Temperature|=U8T_data_L;
		
		if(Temperature<0)
		{
			Temperature&=0x7FFF;
			Temperature=0-Temperature;
		}
		Temperature=Temperature+T_Offset;

//		Temperature=Temperature+T_Temp;

		if(Temperature>=800)Temperature=800;//-9.9-80℃
		if(Temperature<-99)Temperature=-99;

		if(Humidity<0)
		{
			Humidity&=0x7FFF;
			Humidity=0-Humidity;
		}
		Humidity=Humidity+H_Offset;

		if(Humidity>999)Humidity=999;//0-99.9%RH
		if(Humidity<0)Humidity=0;
	}
	else
		Sensor_AnswerFlag = 0;	  // 未收到传感器响应	
	return 1;
}

void THu_Pro()
{
	if(ReadTandHu_Time>=80)
	{
		ReadTandHu_Time = 0;
		Read_Sensor();
	}
}


