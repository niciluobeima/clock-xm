#include "Pin.h"

void main(void)
{
    SensorData_Init();
    SMG_Init();
    READDATE_Pro();
    PCA_Init();
    Serial_Init();

    while (1)
    {
        Display();
        Key_Set();
        SetEdit_Pro();

        Communication_Pro();
        Uart_Receive_Handle();
        Uart2_Receive_Handle();

        SAVEDATE_Pro();
    }
}
