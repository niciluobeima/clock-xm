#ifndef _SWITCH_DETECT_H_
#define _SWITCH_DETECT_H_

#include "Pin.h"

#define SWITCH_DETECT_CHECK_COUNT 10

#define SWITCH_PORT P1

typedef struct
{
    unsigned char target_flag;
    unsigned long target_count;
    unsigned char id;
} PIN_CHECK;

extern unsigned int light_state;
extern PIN_CHECK digital_inputs[8];

extern void switch_detect_pin_init(void);
extern void switch_detect_pin_check(PIN_CHECK *pin_check);
extern void function_switch_detect(PIN_CHECK *pin_check);

void function_switch_detect_io_0(void);
void function_switch_detect_io_1(void);
void function_switch_detect_io_2(void);
void function_switch_detect_io_3(void);
void function_switch_detect_io_4(void);
void function_switch_detect_io_5(void);
void function_switch_detect_io_6(void);
void function_switch_detect_io_7(void);

#endif
