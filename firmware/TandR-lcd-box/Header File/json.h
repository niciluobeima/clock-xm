#ifndef _JSON_H_
#define _JSON_H_

#include "Pin.h"

#define JSON_BUF_SIZE 160 // 上报报文缓冲区大小（含 32 位密钥的凭证头，需大于 110）

/* 上报方式开关：1 = GET（query 参数串，配合 USR-M0 HTTPD Client GET 模式）
 *               0 = POST（JSON body，配合 USR-M0/N510 HTTPD Client POST 模式） */
#define USE_HTTP_GET 0

/* 平台采集盒凭证：在管理台「温湿度采集盒」新增后生成，烧录前填入下面两个值 */
#define SENSOR_ID     "SNR-7035facc1c"
#define SENSOR_SECRET "94F223F5C1DD8F3F798CD5DE9FEBD7A3"

extern unsigned char Report_Flag;

extern void Sensor_Report(SensorData Tem, SensorData Hum);

extern char find_value_number(unsigned char *buf, unsigned char *key, unsigned long *value);
extern char find_value_string(unsigned char *buf, unsigned char *key, unsigned char *value);

#endif