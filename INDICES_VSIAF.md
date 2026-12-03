# Índices diarios de la instalación VSIAF

Fuente local C:/vsiaf/tipocambio.app, SHA-256 7da9c2bd2078cbda87524755bc336f83eef36c54ae04417551c0f2e0d9d220bc. El directorio del módulo incluye TIPCAMB.DBF (offset 41) y TIPCAMBSIN.DBF (666078), con clave DIA/MES/ANO, TC N(8,5), FEULT y USUAR. El ejecutable invoca el APP, relaciona el alias TIPCAMB por fecha y lee TC. Existe una expresión SEEK por año, mes y día con cero cuando falta la fila. El cargador menciona CONFIG.ENTIDAD, 290, TODOS y SIN; el alias por sí solo no identifica la rama para cada registro.

TIPCAMB abarca 1987-01-01 a 2026-12-31; TIPCAMBSIN 1987-01-01 a 2026-12-31. Las series incluyen tipos anteriores al uso de UFV. Para la réplica se seleccionaron 4727 fechas desde 2012 (época del manual que identifica UFV) con una sola cotización por tabla, presente e idéntica en ambas. Se excluyeron fechas ausentes y el duplicado 2017-10-10 (2.22150/2.22157). El servicio no rellena huecos. El tramo final conserva 2.35998 hasta el 31/12/2026 y contiene fechas posteriores a la captura. Son índices del programa para reproducir la instalación, sin certificación oficial.

| Fecha | TIPCAMB | TIPCAMBSIN |
|---|---:|---:|
| 2020-12-11 | 2.35998 | 2.35991 |
| 2020-12-12 | 2.35998 | 2.35984 |
| 2020-12-13 | 2.35998 | 2.35977 |
| 2020-12-14 | 2.35998 | 2.35970 |
| 2020-12-15 | 2.35998 | 2.35963 |
| 2020-12-16 | 2.35998 | 2.35956 |
| 2020-12-17 | 2.35998 | 2.35949 |
| 2020-12-18 | 2.35998 | 2.35942 |
| 2020-12-19 | 2.35998 | 2.35935 |
| 2020-12-20 | 2.35998 | 2.35928 |
| 2020-12-21 | 2.35998 | 2.35921 |
| 2020-12-22 | 2.35998 | 2.35914 |
| 2020-12-23 | 2.35998 | 2.35907 |
| 2020-12-24 | 2.35998 | 2.35900 |
| 2020-12-25 | 2.35998 | 2.35893 |
| 2020-12-26 | 2.35998 | 2.35886 |
| 2020-12-27 | 2.35998 | 2.35879 |
| 2020-12-28 | 2.35998 | 2.35872 |
| 2020-12-29 | 2.35998 | 2.35865 |
| 2020-12-30 | 2.35998 | 2.35858 |
| 2020-12-31 | 2.35998 | 2.35851 |
| 2021-01-01 | 2.35998 | 2.35844 |
| 2021-01-02 | 2.35998 | 2.35837 |
| 2021-01-03 | 2.35998 | 2.35830 |
| 2021-01-04 | 2.35998 | 2.35823 |
| 2021-01-05 | 2.35998 | 2.35816 |
| 2021-01-06 | 2.35998 | 2.35809 |
| 2021-01-07 | 2.35998 | 2.35802 |
| 2021-01-08 | 2.35998 | 2.35795 |
| 2021-01-09 | 2.35998 | 2.35788 |
| 2021-01-10 | 2.35998 | 2.35781 |
