#include "Arden_Buck.h"
#include <MATH.H>

/**
 * @brief 温度值转换：long类型转换为double类型
 *
 * @param temp_value
 * @return double
 */
double convert_temperature(long temp_value)
{
    return (double)temp_value / 10.0;
}

/**
 * @brief Arden Buck方程 水面饱和水汽压
 *
 * @param T
 * @return double
 *
 * @note 适用范围：-50°C to +60°C，精度±0.05%
 */
double calculate_es_buck_water(double T)
{
    return 0.61121 * exp((18.678 - T / 234.5) * (T / (257.14 + T)));
}

/**
 * @brief Arden Buck方程 冰面饱和水汽压
 *
 * @param T
 * @return double
 *
 * @note 适用范围：-100°C to 0°C
 */
double calculate_es_buck_ice(double T)
{
    return 0.61115 * exp((23.036 - T / 333.7) * (T / (279.82 + T)));
}

/**
 * @brief 根据温度自动选择水面或冰面计算
 *
 * @param T
 * @return double
 */
double calculate_es_buck_auto(double T)
{
    if (T >= 0.0)
    {
        return calculate_es_buck_water(T);
    }
    else
    {
        return calculate_es_buck_ice(T);
    }
}

/**
 * @brief 计算相对湿度
 *
 * @param temp
 * @param dew_temp
 * @return double
 */
double calculate_rh_buck(double temp, double dew_temp)
{
    double es = calculate_es_buck_auto(temp);    // 饱和水汽压
    double e = calculate_es_buck_auto(dew_temp); // 实际水汽压

    // 相对湿度 = (实际水汽压 / 饱和水汽压) × 100%
    return (e / es) * 100.0;
}

/**
 * @brief 计算绝对湿度（g/m³）
 *
 * @param temp
 * @param dew_temp
 * @return double
 */
double calculate_absolute_humidity(double temp, double dew_temp)
{
    // 使用Buck方程计算露点对应的水汽压
    double e = calculate_es_buck_auto(dew_temp);

    return (e * 216.7) / (temp + 273.15);
}

/**
 * @brief 相对湿度接口
 *
 * @param temp 温度
 * @param dew_temp 露点温度
 * @return long 湿度（放大10倍）
 */
long get_relative_humidity_decipercent(long temp, long dew_temp)
{
    double hum = 0;

    hum = calculate_rh_buck(convert_temperature(temp), convert_temperature(dew_temp));

    return hum * 10;
}
