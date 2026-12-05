#ifndef __DHT21_H_
#define __DHT21_H_

//#include <STC12C5A60S2.h>
//#include <intrins.h>

#include "Pin.h"


sbit Temperature_Humidity=P2^3;

unsigned char Read_Sensor(void);

extern int Temperature,Humidity;
extern int T_Offset,H_Offset;
extern int T_Up,T_Down,H_Up,H_Down;
extern unsigned char ReadTandHu_Time;
extern unsigned char dis_TandHu[6];

extern void THu_Pro();

#endif