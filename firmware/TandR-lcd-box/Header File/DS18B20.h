#ifndef _DS18B20_H
#define _DS18B20_H

#include "Pin.h"

#define OW_SKIP_ROM 0xcc
#define DS18B20_CONVERT 0x44
#define DS18B20_READ 0xbe


//º¯ÊýÉùÃ÷
void Delay_OneWire(unsigned int t);
void Write_DS18B20(unsigned char dat);
bit Init_DS18B20(void);
unsigned char Read_DS18B20(void);
int Read_temperature(void);

extern unsigned char ReadT_Time;
extern int Temperature,T_Offset;

extern void ReadTemp_Pro();

#endif