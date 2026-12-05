#include "QY.h"

unsigned char change_page_flag = 0;  // 切换页面标志位
unsigned int QY_Counter        = 0;  // 发送计数器
unsigned char QY_Page          = 0;  // 当前页面
bit Power_Status               = 1;  // 电源状态标志位

/**
 * @brief 向QY发送数据
 *
 * @param Send_Buff 发送数据缓冲区
 * @param Buff_Length 发送数据长度
 */
void QY_Send_Buf(unsigned char *Send_Buff, unsigned int Buff_Length)
{
    Uart_Send_Buf(Send_Buff, Buff_Length);
}

void Delay10ms()  //@11.0592MHz
{
    unsigned char i, j, k;

    i = 1;
    j = 108;
    k = 35;
    do
    {
        do
        {
            while (--k)
                ;
        } while (--j);
    } while (--i);
}

// 公用部分--------------------------------
unsigned char xdata SendToQY_Buf[255];
unsigned long SendToQY_TotalLength, SendToQY_ZhiLingLength;
unsigned long SendToQY_SuCaiLength;

/**
 * @brief 处理坐标位置信息
 *
 * @param led_pos 坐标位置结构体
 * @param str 字符串
 * @param str_Length 字符串长度
 */
void SendAddr_Info_Pro(LED_POSITION *led_pos, unsigned char str[], unsigned char str_Length)
{
    unsigned char k = 0;
    // 前导标记（固定）
    SendToQY_Buf[0] = 0xFE;
    SendToQY_Buf[1] = 0x5C;
    SendToQY_Buf[2] = 0x4B;
    SendToQY_Buf[3] = 0x89;

    // 总长度，4字节长度低位字节在前，高位字节在后
    SendToQY_TotalLength = str_Length + 28;
    SendToQY_Buf[4]      = SendToQY_TotalLength % 256;
    SendToQY_Buf[5]      = SendToQY_TotalLength / 256 % 256;
    SendToQY_Buf[6]      = SendToQY_TotalLength / 256 / 256 % 256;
    SendToQY_Buf[7]      = SendToQY_TotalLength / 256 / 256 / 256 % 256;

    // 消息类型
    SendToQY_Buf[8] = 0x60;

    SendToQY_Buf[9]  = 0x00;
    SendToQY_Buf[10] = 0x00;
    SendToQY_Buf[11] = 0x00;
    SendToQY_Buf[12] = 0x00;

    // 具体指令内容长度
    SendToQY_ZhiLingLength = str_Length + 9;
    SendToQY_Buf[13]       = SendToQY_ZhiLingLength % 256;
    SendToQY_Buf[14]       = SendToQY_ZhiLingLength / 256 % 256;
    SendToQY_Buf[15]       = SendToQY_ZhiLingLength / 256 / 256 % 256;
    SendToQY_Buf[16]       = SendToQY_ZhiLingLength / 256 / 256 / 256 % 256;

    // 分隔符,固定填充0x80
    SendToQY_Buf[17] = 0x80;

    // X坐标,低字节在前;Y坐标,低字节在前
    SendToQY_Buf[18] = led_pos->x % 256;
    SendToQY_Buf[19] = led_pos->x / 256 % 256;
    SendToQY_Buf[20] = led_pos->y % 256;
    SendToQY_Buf[21] = led_pos->y / 256 % 256;

    // 保留
    SendToQY_Buf[22] = 0x00;

    // 字符颜色,字节高4位表示数字颜色，低4位表示后缀单位颜色。01-红；02-绿；03-黄。
    // 若该字节=0xff表示该处的颜色由内容编辑软件模板定义。
    SendToQY_Buf[23] = led_pos->color;

    // 字体字号 ,字节高4位表示字体，低4位表示字号。
    // 字体：（从1开始）依次为：宋体、楷体、黑体、隶书、行书。
    // 字号：（从0开始）依次为：12*12、16×16、24×24，32×32、48×48，64×64，80×80，96×96。
    // 若该字节=0xff表示该处的颜色由内容编辑软件模板定义。
    SendToQY_Buf[24] = led_pos->font << 4 | led_pos->size;

    // 字符字节长度
    SendToQY_Buf[25] = str_Length;
    for (k = 0; k < str_Length; k++)
        SendToQY_Buf[26 + k] = str[k];

    // 后导标记（固定）
    SendToQY_Buf[26 + str_Length] = 0xFF;
    SendToQY_Buf[27 + str_Length] = 0xFF;

    QY_Send_Buf(SendToQY_Buf, SendToQY_TotalLength);
    Delay10ms();
}

/**
 * @brief 坐标方式发送字符串
 *
 * @param addr_X 坐标X
 * @param addr_Y 坐标Y
 * @param str 字符串
 * @param str_Length 字符串长度
 * @param colour 颜色 1-红色  2-绿色  3-黄色  4-蓝色  5-紫色  6-青色  7-白色。
 * @param font 字体 （从1开始）依次为：宋体、楷体、黑体、隶书、行书。
 * @param size 字号 （从0开始）依次为：12*12、16×16、24×24，32×32、48×48，64×64，80×80，96×96。
 */
void SendAddr_Pro(unsigned int addr_X, unsigned int addr_Y, unsigned char str[], unsigned char str_Length, unsigned char colour, unsigned char font, unsigned char size)
{
    unsigned char k = 0;
    // 前导标记（固定）
    SendToQY_Buf[0] = 0xFE;
    SendToQY_Buf[1] = 0x5C;
    SendToQY_Buf[2] = 0x4B;
    SendToQY_Buf[3] = 0x89;

    // 总长度，4字节长度低位字节在前，高位字节在后
    SendToQY_TotalLength = str_Length + 28;
    SendToQY_Buf[4]      = SendToQY_TotalLength % 256;
    SendToQY_Buf[5]      = SendToQY_TotalLength / 256 % 256;
    SendToQY_Buf[6]      = SendToQY_TotalLength / 256 / 256 % 256;
    SendToQY_Buf[7]      = SendToQY_TotalLength / 256 / 256 / 256 % 256;

    // 消息类型
    SendToQY_Buf[8] = 0x60;

    SendToQY_Buf[9]  = 0x00;
    SendToQY_Buf[10] = 0x00;
    SendToQY_Buf[11] = 0x00;
    SendToQY_Buf[12] = 0x00;

    // 具体指令内容长度
    SendToQY_ZhiLingLength = str_Length + 9;
    SendToQY_Buf[13]       = SendToQY_ZhiLingLength % 256;
    SendToQY_Buf[14]       = SendToQY_ZhiLingLength / 256 % 256;
    SendToQY_Buf[15]       = SendToQY_ZhiLingLength / 256 / 256 % 256;
    SendToQY_Buf[16]       = SendToQY_ZhiLingLength / 256 / 256 / 256 % 256;

    // 分隔符,固定填充0x80
    SendToQY_Buf[17] = 0x80;

    // X坐标,低字节在前;Y坐标,低字节在前
    SendToQY_Buf[18] = addr_X % 256;
    SendToQY_Buf[19] = addr_X / 256 % 256;
    SendToQY_Buf[20] = addr_Y % 256;
    SendToQY_Buf[21] = addr_Y / 256 % 256;

    // 保留
    SendToQY_Buf[22] = 0x00;

    // 字符颜色,字节高4位表示数字颜色，低4位表示后缀单位颜色。01-红；02-绿；03-黄。
    // 若该字节=0xff表示该处的颜色由内容编辑软件模板定义。
    SendToQY_Buf[23] = colour;

    // 字体字号 ,字节高4位表示字体，低4位表示字号。
    // 字体：（从1开始）依次为：宋体、楷体、黑体、隶书、行书。
    // 字号：（从0开始）依次为：12*12、16×16、24×24，32×32、48×48，64×64，80×80，96×96。
    // 若该字节=0xff表示该处的颜色由内容编辑软件模板定义。
    SendToQY_Buf[24] = font << 4 | size;

    // 字符字节长度
    SendToQY_Buf[25] = str_Length;
    for (k = 0; k < str_Length; k++)
        SendToQY_Buf[26 + k] = str[k];

    // 后导标记（固定）
    SendToQY_Buf[26 + str_Length] = 0xFF;
    SendToQY_Buf[27 + str_Length] = 0xFF;
    QY_Send_Buf(SendToQY_Buf, SendToQY_TotalLength);
    Delay10ms();
}

/**
 * @brief 发送GB2312编码的字符串
 *
 * @param UID 素材UID
 * @param height 高度
 * @param width 宽度
 * @param str 字符串
 * @param str_Length 字符串长度
 * @param dis_Mode 显示模式 1---从右向左移 2---从左向右移动 3---从下向上移动 4---从上向下移动 5---从右向左展开
 *                         6---从左向右展开 7---从下向上展开 8---从上向下展开 9---立即显示 10---从中间向两边展开
 *                         11—-从两边向中间展开 12—从中间向上下展开 13—从上下向中间展开 14—闪烁 15—右百叶 16—下百叶
 * @param colour 颜色 1-红色  2-绿色  3-黄色  4-蓝色  5-紫色  6-青色  7-白色；
 * @param font 字体 （从1开始）依次为：宋体、楷体、黑体、隶书、行书。
 * @param size 字号 （从0开始）依次为：12*12、16×16、24×24，32×32、48×48，64×64，80×80，96×96。
 * @param stay 停留时间
 */
void SendGB2312_Pro(unsigned char UID, unsigned int height, unsigned int width, unsigned char str[], unsigned int str_Length, unsigned char dis_Mode, unsigned char colour, unsigned char font, unsigned char size, unsigned char stay)
{
    unsigned char m = 0;
    // 包头标记,4Byte
    SendToQY_Buf[0] = 0xFE;
    SendToQY_Buf[1] = 0x5C;
    SendToQY_Buf[2] = 0x4B;
    SendToQY_Buf[3] = 0x89;
    // 总长度=文本具体内容长度+84.
    SendToQY_TotalLength = str_Length + 84;
    SendToQY_Buf[4]      = SendToQY_TotalLength % 256;
    SendToQY_Buf[5]      = SendToQY_TotalLength / 256 % 256;
    SendToQY_Buf[6]      = SendToQY_TotalLength / 256 / 256 % 256;
    SendToQY_Buf[7]      = SendToQY_TotalLength / 256 / 256 / 256 % 256;
    // 消息类型,上位机发给显示屏的素材内容。
    SendToQY_Buf[8] = 0x31;
    // 发送ID,是上位机下发到控制卡的命令辅助标记，控制卡取出来后发确认信息给服务器时带上这个发送ID。如果是控制卡主动发送给上位机的信息，则发送ID填0即可。
    SendToQY_Buf[9]  = 0x00;
    SendToQY_Buf[10] = 0x00;
    SendToQY_Buf[11] = 0x00;
    SendToQY_Buf[12] = 0x00;
    // 具体指令长度=文本内容长度+65
    SendToQY_ZhiLingLength = str_Length + 65;
    SendToQY_Buf[13]       = SendToQY_ZhiLingLength % 256;
    SendToQY_Buf[14]       = SendToQY_ZhiLingLength / 256 % 256;
    SendToQY_Buf[15]       = SendToQY_ZhiLingLength / 256 / 256 % 256;
    SendToQY_Buf[16]       = SendToQY_ZhiLingLength / 256 / 256 / 256 % 256;

    // 素材UID,9Byte,见内容编辑软件中内码文字的“素材UID”。
    SendToQY_Buf[17] = 0x30;
    SendToQY_Buf[18] = 0x30;
    SendToQY_Buf[19] = 0x30;
    SendToQY_Buf[20] = 0x30;
    SendToQY_Buf[21] = 0x30;
    SendToQY_Buf[22] = 0x30;
    SendToQY_Buf[23] = 0x30 + UID / 100 % 10;
    SendToQY_Buf[24] = 0x30 + UID / 10 % 10;
    SendToQY_Buf[25] = 0x30 + UID % 10;
    // 分隔符,‘,’
    SendToQY_Buf[26] = 0x2C;
    // 显示方式:1---从右向左移2---从左向右移动3---从下向上移动4---从上向下移动5---从右向左展开
    // 6---从左向右展开7---从下向上展开8---从上向下展开9---立即显示10---从中间向两边展开
    // 11—-从两边向中间展开12—从中间向上下展开13—从上下向中间展开14—闪烁15—右百叶16—下百叶
    SendToQY_Buf[27] = dis_Mode;

    // 显示速度,范围：0~8—数值越大，移动速度越慢。
    SendToQY_Buf[28] = 0x08;
    // 停留时间,0---不停留，255---一直静止显示,其它值--*5秒
    SendToQY_Buf[29] = stay;
    // 播放起始结束日期,12Byte
    SendToQY_Buf[30] = 0x30;
    SendToQY_Buf[31] = 0x31;
    SendToQY_Buf[32] = 0x30;
    SendToQY_Buf[33] = 0x31;
    SendToQY_Buf[34] = 0x30;
    SendToQY_Buf[35] = 0x31;
    SendToQY_Buf[36] = 0x39;
    SendToQY_Buf[37] = 0x39;
    SendToQY_Buf[38] = 0x31;
    SendToQY_Buf[39] = 0x32;
    SendToQY_Buf[40] = 0x33;
    SendToQY_Buf[41] = 0x31;
    // 素材属性长度,4Byte,不含这4个字节。
    SendToQY_Buf[42] = 0x13;
    SendToQY_Buf[43] = 0x00;
    SendToQY_Buf[44] = 0x00;
    SendToQY_Buf[45] = 0x00;
    // 素材属性字节串
    SendToQY_Buf[46] = 0x55;
    SendToQY_Buf[47] = 0xAA;  // 标志字节：0x55,0xaa。
    SendToQY_Buf[48] = 0x00;
    SendToQY_Buf[49] = 0x00;  // 保留（2字节）,填充00
    SendToQY_Buf[50] = 0x37;  // 0x37-单一格式内码文本信息。
    SendToQY_Buf[51] = 0x32;  // 素材存储方式： 0x31-存flash,掉电保存；0x32:存ram,掉电不保存。
    SendToQY_Buf[52] = 0x32;  // 素材更新时刻：0x31-发送所有素材完毕，立即更新所有素材显示；0x32-发送本素材完毕，立即更新本素材，不影响其它区域素材的显示。

    // 与素材内容属性段配合的12个字节：
    SendToQY_Buf[53] = 0x31;  // 本文本的起始传送标记：0x31—起始；
    SendToQY_Buf[54] = 0x32;  // 显示屏像素色彩：0x31:单基色，0x32:双基色；
    SendToQY_Buf[55] = 0x31;  // 图片发送编码方式：0x31:第一种；
    SendToQY_Buf[56] = 0x30;
    SendToQY_Buf[57] = 0x30;  // 保留：2字节，填充0x30；
    width /= 8;
    SendToQY_Buf[58] = width % 256;
    SendToQY_Buf[59] = width / 256;  // 本显示区域像素长度字节: 2字节，数值为所在区域长度点阵数除以8的值，低字节在前；
    SendToQY_Buf[60] = height % 256;
    SendToQY_Buf[61] = height / 256;  // 本显示区域像素高度字节：数值为所在区域高度点阵数，2字节，低字节在前；
    // 字符颜色：1字节，01-红；02-绿；03-黄；
    SendToQY_Buf[62] = colour;
    // 字体字号：1字节，高4位表示字体，低4位表示字号；
    // 字体：（从1 开始）依次为：宋体、楷体、黑体、隶书、行书。字号：（从0开始） 依次为：12*12、 16×16、24×24，32×32、48×48，64×64，80×80，96×96。
    SendToQY_Buf[63] = font << 4 | size;

    // 保留，1字节
    SendToQY_Buf[64]     = 0x00;
    SendToQY_SuCaiLength = str_Length + 10;  // 素材具体内容总长度,不含这4个字节。
    SendToQY_Buf[65]     = SendToQY_SuCaiLength % 256;
    SendToQY_Buf[66]     = SendToQY_SuCaiLength / 256 % 256;
    SendToQY_Buf[67]     = SendToQY_SuCaiLength / 256 / 256 % 256;
    SendToQY_Buf[68]     = SendToQY_SuCaiLength / 256 / 256 / 256 % 256;
    // 素材具体内容,本命令中一条文本素材所有字节长度不要超过1K。
    for (m = 0; m < str_Length; m++)
        SendToQY_Buf[69 + m] = str[m];
    // 文本具体内容后面跟随传送控制码,该部分内容长度也记入到素材具体内容总长度，10字节
    SendToQY_Buf[69 + str_Length] = 0xFF;
    SendToQY_Buf[70 + str_Length] = 0x00;  // 标志字节：2字节      0xFF  0x00 ；
    SendToQY_Buf[71 + str_Length] = 0x01;
    SendToQY_Buf[72 + str_Length] = 0x00;  // 本次通讯发送文本素材的序号：2字节，低字节在前；序号从01开始，顺序增加。
    SendToQY_Buf[73 + str_Length] = 0x01;
    SendToQY_Buf[74 + str_Length] = 0x00;
    SendToQY_Buf[75 + str_Length] = 0x01;
    SendToQY_Buf[76 + str_Length] = 0x00;  // 文本类素材固定传送：4字节，01  00  01  00；
    SendToQY_Buf[77 + str_Length] = 0x00;
    SendToQY_Buf[78 + str_Length] = 0x00;  // 保留:2字节  00  00。
    SendToQY_Buf[79 + str_Length] = 0x2D;
    SendToQY_Buf[80 + str_Length] = 0x31;
    SendToQY_Buf[81 + str_Length] = 0x2C;  // 发送过程结束标记:服务器发送素材内容最后一条为”结束素材” , 即素材ID为“-1“的素材表示本次通讯过程全部结束。以此通知客户机立即更新节目单和素材内容。填充：2D  31  2C。
    SendToQY_Buf[82 + str_Length] = 0xFF;
    SendToQY_Buf[83 + str_Length] = 0xFF;

    QY_Send_Buf(SendToQY_Buf, SendToQY_TotalLength);
    Delay10ms();
}

/**
 * @brief 切换页面
 *
 * @param page 页面编号 从1开始
 */
void ShiftPage(unsigned char page)
{
    // 前导标记（固定）
    SendToQY_Buf[0] = 0xFE;
    SendToQY_Buf[1] = 0x5C;
    SendToQY_Buf[2] = 0x4B;
    SendToQY_Buf[3] = 0x89;

    SendToQY_Buf[4] = 0x15;
    SendToQY_Buf[5] = 0x00;
    SendToQY_Buf[6] = 0x00;
    SendToQY_Buf[7] = 0x00;  // 总长度，4字节长度低位字节在前，高位字节在后

    SendToQY_Buf[8] = 0x66;  // 消息类型

    SendToQY_Buf[9]  = 0x92;
    SendToQY_Buf[10] = 0x79;
    SendToQY_Buf[11] = 0x95;
    SendToQY_Buf[12] = 0x72;  // ID，填4字节0即可。如需要串口具备寻址能力，可以前3字节填充0xff,第4字节填充485地址，则只有符合本卡地址的命令才接收处理，其它命令不处理。

    SendToQY_Buf[13] = 0x02;
    SendToQY_Buf[14] = 0x00;
    SendToQY_Buf[15] = 0x00;
    SendToQY_Buf[16] = 0x00;  // 具体指令内容长度

    SendToQY_Buf[17] = page;  ////素材列表编号（1），素材列表编号的反码（1）。若素材列表编号为0，表示解除点播功能。
    SendToQY_Buf[18] = (0xff - page);

    SendToQY_Buf[19] = 0xFF;
    SendToQY_Buf[20] = 0xFF;  // 后导标记（固定）

    QY_Send_Buf(SendToQY_Buf, 21);
    Delay10ms();
}

/*******************时间校准********************/
void SendToQY_Time()
{
    unsigned char i = 0;
    unsigned char buf[30];

    buf[i++] = 0xFE;
    buf[i++] = 0x5C;
    buf[i++] = 0x4B;
    buf[i++] = 0x89;
    buf[i++] = 0x26;
    buf[i++] = 0x00;
    buf[i++] = 0x00;
    buf[i++] = 0x00;
    buf[i++] = 0x63;
    buf[i++] = 0x00;
    buf[i++] = 0x00;
    buf[i++] = 0x00;
    buf[i++] = 0x00;
    buf[i++] = 0x13;
    buf[i++] = 0x00;
    buf[i++] = 0x00;
    buf[i++] = 0x00;
    buf[i++] = 0x31;
    buf[i++] = 0x23;
    buf[i++] = 0x32;
    buf[i++] = 0x30;

    buf[i++] = (Time.year) / 10 + 0x30;
    buf[i++] = (Time.year) % 10 + 0x30;
    buf[i++] = Time.month / 10 + 0x30;
    buf[i++] = Time.month % 10 + 0x30;
    buf[i++] = Time.day / 10 + 0x30;
    buf[i++] = Time.day % 10 + 0x30;
    buf[i++] = Time.week / 10 + 0x30;
    buf[i++] = Time.week % 10 + 0x30;
    buf[i++] = Time.hour / 10 + 0x30;
    buf[i++] = Time.hour % 10 + 0x30;
    buf[i++] = Time.minute / 10 + 0x30;
    buf[i++] = Time.minute % 10 + 0x30;
    buf[i++] = Time.second / 10 + 0x30;
    buf[i++] = Time.second % 10 + 0x30;

    buf[i++] = 0x23;
    buf[i++] = 0xFF;
    buf[i++] = 0xFF;

    QY_Send_Buf(buf, i);
    Delay10ms();
}

/**
 * @brief 电源开关
 *
 * @param on_off 0:关闭 1:开启
 */
void Power_On_Off(unsigned char on_off)
{
    code unsigned char Power_On_Code[]  = {0xFE, 0x5C, 0x4B, 0x89, 0x13, 0x00, 0x00, 0x00, 0x51, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0xFF, 0xFF};
    code unsigned char Power_Off_Code[] = {0xFE, 0x5C, 0x4B, 0x89, 0x13, 0x00, 0x00, 0x00, 0x52, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0xFF, 0xFF};

    if (on_off == 0)
    {
        QY_Send_Buf(Power_Off_Code, sizeof(Power_Off_Code));
    }
    else
    {
        QY_Send_Buf(Power_On_Code, sizeof(Power_On_Code));
    }
}

/**
 * @brief 将数据限制在量程范围内
 *
 * @param sensor_data
 */
void Constrain_SensorData(SensorData *sensor_data)
{
    if (sensor_data->value > sensor_data->range_max.value)
    {
        sensor_data->value = sensor_data->range_max.value;
    }
    else if (sensor_data->value < sensor_data->range_min.value)
    {
        sensor_data->value = sensor_data->range_min.value;
    }
}
