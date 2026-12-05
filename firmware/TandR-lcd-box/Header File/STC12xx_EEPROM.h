#ifndef STC12xx_EEPROM_H_
#define STC12xx_EEPROM_H_

extern bit SAVETHU;

void ISP_IAP_enable(void);
void ISP_DI(void);
void ISP_EN(void);
extern unsigned char Byte_read(unsigned int byte_addr);
extern void Byte_program(unsigned int byte_addr, unsigned char original_data);
extern void Sector_erase(unsigned int sector_addr);

//unsigned char arrayread(unsigned int begin_addr, unsigned int len,unsigned char *array);
//unsigned char arraywrite(unsigned int begin_addr, unsigned int len,unsigned char *array);

/* 定义几个数据存储的位置 *//* MCU: STC12C5A16S2  0000H - 1FFFH */
#define ID_addr0   	0x0000
#define ID_addr1 	0x0200
#define ID_addr2   	0x0400
#define ID_addr3   	0x0600
#define ID_addr4   	0x0800
#define ID_addr5   	0x0A00
#define ID_addr6   	0x0C00
#define ID_addr7   	0x0E00
#define ID_addr8   	0x1000
#define ID_addr9   	0x1200
#define ID_addr10  	0x1400
#define ID_addr11  	0x1600
#define ID_addr12  	0x1800
#define ID_addr13  	0x1A00
#define ID_addr14  	0x1C00
#define ID_addr15  	0x1E00

extern void SAVEDATE_Pro();
extern void READDATE_Pro();

#endif