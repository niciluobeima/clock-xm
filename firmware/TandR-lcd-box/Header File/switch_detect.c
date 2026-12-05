#include "switch_detect.h"
#include <STDIO.H>
#include <STRING.H>

unsigned int light_state = 1;
PIN_CHECK digital_inputs[8];

/**
 * @brief 初始化开关传感器引脚
 *
 * @param pin_check 引脚检查结构体指针
 * @param pin 引脚号
 */
void switch_detect_pin_init_help(PIN_CHECK *pin_check, unsigned char pin)
{
    pin_check->target_flag = 0;
    pin_check->target_count = 0;
    pin_check->id = pin;
}

/**
 * @brief 初始化所有开关传感器引脚
 *
 */
void switch_detect_pin_init(void)
{
    P1M0 &= ~0xf0;
    P1M1 |= 0xf0;

    switch_detect_pin_init_help(&digital_inputs[4], 4);
    switch_detect_pin_init_help(&digital_inputs[5], 5);
    switch_detect_pin_init_help(&digital_inputs[6], 6);
    switch_detect_pin_init_help(&digital_inputs[7], 7);
}

/**
 * @brief 检查开关传感器引脚状态
 *
 * @param pin_check 引脚检查结构体指针
 */
void switch_detect_pin_check(PIN_CHECK *pin_check)
{
    if (((SWITCH_PORT >> pin_check->id) & 0x01) == 0)
    {
        pin_check->target_count++;

        if (pin_check->target_count >= SWITCH_DETECT_CHECK_COUNT && pin_check->target_flag == 0)
        {
            pin_check->target_flag = 1;
            pin_check->target_count = 0;

            function_switch_detect(pin_check);
        }
    }
    else
    {
        pin_check->target_flag = 0;
        pin_check->target_count = 0;
    }
}

void function_switch_detect(PIN_CHECK *pin_check)
{
    switch (pin_check->id)
    {
    case 0:
        function_switch_detect_io_0();
        break;
    case 1:
        function_switch_detect_io_1();
        break;
    case 2:
        function_switch_detect_io_2();
        break;
    case 3:
        function_switch_detect_io_3();
        break;
    case 4:
        function_switch_detect_io_4();
        break;
    case 5:
        function_switch_detect_io_5();
        break;
    case 6:
        function_switch_detect_io_6();
        break;
    case 7:
        function_switch_detect_io_7();
        break;
    default:
        break;
    }
}

void function_switch_detect_io_0(void)
{
}

void function_switch_detect_io_1(void)
{
}

void function_switch_detect_io_2(void)
{
}

void function_switch_detect_io_3(void)
{
}

void function_switch_detect_io_4(void)
{
    Actual_Production.value++;

    SAVETHU = 1;
}

void function_switch_detect_io_5(void)
{
}

void function_switch_detect_io_6(void)
{
}

void function_switch_detect_io_7(void)
{
}
