/******************************************
STC12C5A16S2 系列单片机 EEPROM/IAP 功能测试程序演示
*************************************************/
#include "Pin.h"

bit SAVETHU = 0; // 写入EEPROM使能标志位

#define NO_DEFAULT 0xFFFF

#define ERROR 0
#define OK 1

#define PerSector 512

#define RdCommand 0x01 // 定义ISP的操作命令
#define PrgCommand 0x02
#define EraseCommand 0x03
#define WaitTime 0x01 //  定义CPU的等待时间		   //寄存器申明
sfr ISP_DATA = 0xc2;  //  Flash数据寄存器
sfr ISP_ADDRH = 0xc3; //  Flash高字节地址寄存器
sfr ISP_ADDRL = 0xc4; //  Flash低字节地址寄存器
sfr ISP_CMD = 0xc5;	  //  Flash命令模式寄存器
sfr ISP_TRIG = 0xc6;  //  Flash命令触发寄存器
sfr ISP_CONTR = 0xc7; //  SP/IAP 控制寄存器

// unsigned char arrayread(unsigned int begin_addr, unsigned int len,unsigned char *array);
// unsigned char arraywrite(unsigned int begin_addr, unsigned int len,unsigned char *array);

/* ================ 打开 ISP,IAP 功能 ================= */
void ISP_IAP_enable(void)
{
	EA = 0;							  /* 关中断   */
	ISP_CONTR = ISP_CONTR & 0x18;	  /* 0001,1000 */
	ISP_CONTR = ISP_CONTR | WaitTime; /* 写入硬件延时 */
	ISP_CONTR = ISP_CONTR | 0x80;	  /* ISPEN=1  */
}

/* =============== 关闭 ISP,IAP 功能 ================== */
void ISP_DI(void)
{
	ISP_CONTR = ISP_CONTR & 0x7f; /* ISPEN = 0 */
	ISP_TRIG = 0x00;
	EA = 1; /* 开中断 */
}

void ISP_EN(void)
{
	ISP_IAP_enable(); // 打开 ISP,IAP 功能
	ISP_TRIG = 0x5a;  // 触发ISP_IAP命令字节1
	ISP_TRIG = 0xa5;  // 触发ISP_IAP命令字节2
	_nop_();
}
/*******************************************************/
// unsigned char byte_read(unsigned int byte_addr)
unsigned char Byte_read(unsigned int byte_addr)
{
	ISP_ADDRH = (unsigned char)(byte_addr >> 8); // 地址赋值
	ISP_ADDRL = (unsigned char)(byte_addr & 0x00ff);
	ISP_CMD = ISP_CMD & 0xf8;	   // 清除低3位
	ISP_CMD = ISP_CMD | RdCommand; // 写入读命令
	ISP_EN();					   // 触发执行
	ISP_DI();					   // 关闭ISP,IAP功能
	return (ISP_DATA);			   // 返回读到的数据
}

// void byte_write(unsigned int byte_addr, unsigned char original_data)
void Byte_program(unsigned int byte_addr, unsigned char original_data)
{
	ISP_ADDRH = (unsigned char)(byte_addr >> 8); // 取地址
	ISP_ADDRL = (unsigned char)(byte_addr & 0x00ff);
	ISP_CMD = ISP_CMD & 0xf8;		// 清低3位
	ISP_CMD = ISP_CMD | PrgCommand; // 写命令2
	ISP_DATA = original_data;		// 写入数据准备
	ISP_EN();						// 触发执行
	ISP_DI();						// 关闭IAP功能
}

/*******************************************/
/* ================== 扇区擦除 ======================== */
// void Sector_Erase(unsigned int sector_addr)
void Sector_erase(unsigned int sector_addr)
{
	unsigned int iSectorAddr;
	iSectorAddr = (sector_addr & 0xfe00); /* 取扇区地址 */
	ISP_ADDRH = (unsigned char)(iSectorAddr >> 8);
	ISP_ADDRL = 0x00;
	ISP_CMD = ISP_CMD & 0xf8;		  /* 清空低3位  */
	ISP_CMD = ISP_CMD | EraseCommand; /* 擦除命令3  */
	ISP_EN();						  /* 触发执行  */
	ISP_DI();						  /* 关闭ISP,IAP功能 */
}

/**
 * @brief READ_THU()辅助函数 读取2个字节数据
 *
 * @param sensor_data 要读取的数值
 * @param add 要读取的地址
 * @param num 辅助指针
 * @param default_data 默认值
 */
void Half_Word_Read(unsigned int *sensor_data, unsigned int add, unsigned char *num, int default_data)
{
	unsigned int copy = 0;

	copy = Byte_read(add + *num);
	*num += 1;
	copy = (copy << 8) | Byte_read(add + *num);
	*num += 1;

	*sensor_data = copy;

	if (default_data == NO_DEFAULT)
	{
		return;
	}

	if (*sensor_data == 0xFFFF)
	{
		*sensor_data = default_data;
	}
}

/**
 * @brief READ_THU()辅助函数 读取4个字节数据
 *
 * @param sensor_data 要读取的数值
 * @param add 要读取的地址
 * @param num 辅助指针
 * @param default_data 默认值
 */
void Word_Read(unsigned long *sensor_data, unsigned int add, unsigned char *num, long default_data)
{
	unsigned long copy = 0;

	copy = Byte_read(add + *num);
	*num += 1;
	copy = (copy << 8) | Byte_read(add + *num);
	*num += 1;
	copy = (copy << 8) | Byte_read(add + *num);
	*num += 1;
	copy = (copy << 8) | Byte_read(add + *num);
	*num += 1;

	*sensor_data = copy;

	if (default_data == NO_DEFAULT)
	{
		return;
	}

	if (*sensor_data == 0xFFFFFFFF)
	{
		*sensor_data = default_data;
	}
}

/**
 * @brief SAVE_THU()辅助函数 写入2个字节数据
 *
 * @param sensor_data 要写入的数值
 * @param add 要写入的地址
 * @param num 辅助指针
 */
void Half_Word_Program(unsigned int sensor_data, unsigned int add, unsigned char *num)
{
	Byte_program(add + *num, sensor_data >> 8 & 0xFF);
	*num += 1;
	Byte_program(add + *num, sensor_data & 0xFF);
	*num += 1;
}

/**
 * @brief SAVE_THU()辅助函数 写入4个字节数据
 *
 * @param sensor_data 要写入的数值
 * @param add 要写入的地址
 * @param num 辅助指针
 */
void Word_Program(unsigned long sensor_data, unsigned int add, unsigned char *num)
{
	Byte_program(add + *num, sensor_data >> 24 & 0xFF);
	*num += 1;
	Byte_program(add + *num, sensor_data >> 16 & 0xFF);
	*num += 1;
	Byte_program(add + *num, sensor_data >> 8 & 0xFF);
	*num += 1;
	Byte_program(add + *num, sensor_data & 0xFF);
	*num += 1;
}

/**
 * @brief 批量写入EEPROM执行函数
 *
 */
void SAVE_THU(void)
{
	unsigned char num = 0;

	Sector_erase(ID_addr0);

	/*写入补偿值*/
	Word_Program((unsigned long)Temperature.offsets.value, ID_addr0, &num);
	Word_Program((unsigned long)Humidity.offsets.value, ID_addr0, &num);

	/*写入量程上下限*/
	Word_Program((unsigned long)Temperature.range_max.value, ID_addr0, &num);
	Word_Program((unsigned long)Temperature.range_min.value, ID_addr0, &num);

	Word_Program((unsigned long)Humidity.range_max.value, ID_addr0, &num);
	Word_Program((unsigned long)Humidity.range_min.value, ID_addr0, &num);
}

/**
 * @brief 批量读取EEPROM执行函数
 *
 */
void READ_THU(void)
{
	unsigned char num = 0;

	/*读取补偿值*/
	Word_Read((unsigned long *)&Temperature.offsets.value, ID_addr0, &num, NO_DEFAULT);
	Word_Read((unsigned long *)&Humidity.offsets.value, ID_addr0, &num, NO_DEFAULT);

	/*读取量程上下限*/
	Word_Read((unsigned long *)&Temperature.range_max.value, ID_addr0, &num, Default_Temperature_Range_Max);
	Word_Read((unsigned long *)&Temperature.range_min.value, ID_addr0, &num, Default_Temperature_Range_Min);

	Word_Read((unsigned long *)&Humidity.range_max.value, ID_addr0, &num, Default_Humidity_Range_Max);
	Word_Read((unsigned long *)&Humidity.range_min.value, ID_addr0, &num, Default_Humidity_Range_Min);

	/*数据钳制：补偿值超出±999时视为无效数据（如空EEPROM读出的0xFFFFFFFF），置0*/
	if ((Temperature.offsets.value > 999) || (Temperature.offsets.value < -999))
	{
		Temperature.offsets.value = 0;
	}

	if ((Humidity.offsets.value > 999) || (Humidity.offsets.value < -999))
	{
		Humidity.offsets.value = 0;
	}
}

/**
 * 写EEPROM数据处理
 */
void SAVEDATE_Pro()
{
	if (SAVETHU == 1)
	{
		SAVETHU = 0;
		SAVE_THU();
	}
}

/**
 * 读EEPROM数据处理
 */
void READDATE_Pro()
{
	READ_THU();
}
