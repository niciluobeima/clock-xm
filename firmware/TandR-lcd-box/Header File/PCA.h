#ifndef _PCA_H_
#define _PCA_H_

#include "Pin.h"

#define Fose  11059200 						//晶振

#define PCA_Time  25  					    //定时时间，ms

#define PCA_T  (PCA_Time*Fose/12/1000)		//PCA计数器计数值

extern unsigned char count;
extern void PCA_Init();

#endif