#include "Moisture content.h"
#include <math.h>

unsigned int moisture_content_counter = 0;

/*
 * 【函数名称】trans_long_float
 * 【功能描述】将放大10倍的整数温度转换为浮点型温度
 * 【输入参数】temp：放大10倍的整数（如256表示25.6℃）
 * 【返回值】转换后的浮点型温度（如25.6）
 */
double trans_long_float(long temp)
{
    double temp_re;
    temp_re = (double)(temp * 1.0 / 10);
    return temp_re;
}

/*
 * 【函数名称】calc_saturation_vapor_pressure
 * 【功能描述】计算饱和水汽压（根据露点温度，区分水面和冰面）
 * 【输入参数】Td：露点温度（℃）
 * 【返回值】饱和水汽压（单位：hPa）
 * 【实现逻辑】
 *   1. 当Td≥ 0℃：计算水面饱和水汽压
 *      - 0~50℃：使用ASHRAE公式（Teten改进公式）
 *      - >50℃：使用Sonntag公式（高温环境更准确）
 *   2. 当Td< 0℃：计算冰面饱和水汽压
 *      - -20~0℃：使用改进的Murray公式
 *      - -40~-20℃：优化低温参数
 *      - < -40℃：极低温参数
 */
double calc_saturation_vapor_pressure(double Td)
{
    double es;

    // 1. 超低温区域：Td≤ -40℃ (Goff-Gratch公式)
    if (Td <= -40.0)
    {
        double tk = C_TO_K(Td);
        double exponent = (-2698.5 / tk) + 12.558 - (0.0073 * tk);
        es = pow(10.0, exponent); // 双精度版本的10次方函数
    }
    // 2. 低温结冰区域：-40℃ < Td< 0℃ (冰面公式)
    else if (Td < 0.0)
    {
        double exponent = (22.46 * Td) / (Td + 272.62);
        es = 6.112 * exp(exponent); // 双精度指数函数
    }
    // 3. 常温非结冰区域：0℃ ≤ Td≤ 50℃ (水面公式)
    else if (Td <= 50.0)
    {
        // 公式：es = 6.112 * exp(17.62*Td/(Td+243.12))
        double exponent = (17.62 * Td) / (Td + 243.12);
        es = 6.112 * exp(exponent);
    }
    // 4. 高温区域：Td> 50℃ (增强型Teten公式)
    else
    {
        // 公式：es = 6.112 * exp(17.269*Td/(Td+237.3))
        double exponent = (17.269 * Td) / (Td + 237.3);
        es = 6.112 * exp(exponent);
    }

    return es; // 返回饱和水汽压，单位：hPa
}

/*
 * 【函数名称】calc_table_ppmw
 * 【功能描述】根据露点温度计算重量比PPmw（单位：百万分比重量）
 * 【输入参数】Td：露点温度（℃）
 * 【返回值】计算得到的PPmw值（失败返回-1.0）
 * 【计算逻辑】
 *   1. 调用calc_saturation_vapor_pressure获取饱和水汽压es
 *   2. 计算混合比w = 622 × (es / (大气压 - es))
 *   3. 转换为重量比：PPmw = w × 2398（经验系数，来自客户表格）
 *   【备注】大气压默认使用标准大气压1013.25 hPa
 */
long calc_table_ppmw(long Td, long pressure)
{
    double es, w, ppmw;
    double Pressure = pressure / 100.0l;
    es = calc_saturation_vapor_pressure(trans_long_float(Td));

    // 防止除零错误（es接近大气压时）
    if (Pressure - es <= 1.0l)
    {
        return 0;
    }

    if (Pressure < 500.0 || Pressure > 1100.0)
    {
        return 0; // 强制返回0，避免后续计算
    }

    // 计算混合比w
    w = 621.97l * (es / (Pressure - es));

    ppmw = (w / (w + 1000.0l)) * 10000000.0l; // 10的7次方

    return ppmw;
}

void Get_Moisture_Content()
{
    if (moisture_content_counter >= 40)
    {
        moisture_content_counter = 0;

        Moisture_content.value = calc_table_ppmw(Dew_point.value, Diff_pressure.offsets.value);
    }
}
