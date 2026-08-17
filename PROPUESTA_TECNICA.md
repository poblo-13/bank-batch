# Propuesta Técnica - Banco XYZ

## 1. Objetivo

La propuesta consiste en modernizar tres procesos legacy del Banco XYZ utilizando Spring Batch, permitiendo automatizar la lectura, validación, transformación y almacenamiento de información proveniente de archivos CSV.

La solución contempla los siguientes procesos:

- Reporte de transacciones diarias.
- Cálculo de intereses mensuales.
- Generación de estados de cuenta anuales.

## 2. Arquitectura de la solución

Cada proceso fue implementado mediante Jobs y Steps de Spring Batch, utilizando los siguientes componentes principales:

- **ItemReader:** lectura de información desde archivos CSV.
- **ItemProcessor:** validación y transformación de los datos.
- **ItemWriter:** almacenamiento de los resultados procesados en MySQL.
- **JobRepository:** registro y seguimiento de las ejecuciones de los Jobs y Steps.

El flujo general utilizado es:

```text
Archivo CSV
    ↓
ItemReader
    ↓
ItemProcessor
    ↓
ItemWriter
    ↓
MySQL / Reporte de salida
```

## 3. Procesos implementados

### Job 1: Transacciones diarias

El Job transaccionesJob procesa el archivo transacciones.csv.

Durante el procesamiento se realizan validaciones sobre el monto, tipo de transacción, fecha y posibles registros duplicados.

Los registros válidos son almacenados en la tabla transacciones_procesadas.

Al finalizar se genera un resumen con:
- Total de transacciones procesadas.
- Anomalías detectadas.
- Cantidad de débitos y créditos.
- Monto total procesado.
- Resumen de movimientos agrupados por fecha.

### Job 2: Cálculo de intereses mensuales

El Job interesesJob procesa el archivo intereses.csv.

Se procesan cuentas de tipo ahorro y préstamo. Las cuentas hipotecarias son filtradas debido a que no forman parte del cálculo solicitado.

Para efectos de esta actividad se utilizan tasas simuladas:
- Ahorro: 0,5% mensual.
- Préstamo: 1,5% mensual.

Estas tasas corresponden únicamente a una simulación del proyecto y no representan tasas reales de una institución bancaria.

Los resultados son almacenados en la tabla intereses_calculados, incluyendo saldo inicial, tasa aplicada, interés calculado y saldo final.

### Job 3: Estados de cuenta anuales

El Job cuentasAnualesJob procesa el archivo cuentas_anuales.csv.

Se validan los tipos de movimientos y sus montos:
- Los depósitos deben poseer un monto mayor que cero.
- Los retiros deben registrar valores negativos.
- Las compras deben registrar valores negativos.

Los movimientos válidos son almacenados en la tabla movimientos_anuales.

Posteriormente se genera el archivo:
- output/reporte_anual_auditoria.csv

Este reporte contiene los movimientos ordenados por cuenta y fecha, además de un saldo acumulado calculado a partir de los movimientos presentes en el archivo.

## 4. Manejo de errores

Los Steps principales utilizan procesamiento tolerante a fallos mediante Spring Batch.

Los registros que no cumplen con las reglas de validación generan una excepción controlada y son omitidos mediante una política de skip, permitiendo que el resto del archivo continúe siendo procesado.

Para los errores de validación de los datos no se utiliza retry, debido a que volver a procesar un dato inválido no solucionaría el problema.

## 5. Persistencia

La solución utiliza MySQL como base de datos.

Spring Data JPA permite almacenar los resultados procesados en las tablas correspondientes, mientras que Spring Batch utiliza sus propias tablas de metadatos para registrar información sobre cada ejecución de los Jobs y Steps.

Los valores monetarios son manejados mediante BigDecimal y las fechas mediante LocalDate.

## 6. Rendimiento y procesamiento

Los registros son procesados mediante el modelo Chunk de Spring Batch.

Se configuró un tamaño de Chunk de 5 registros para esta implementación.

El procesamiento por Chunk permite gestionar los registros en grupos, evitando procesar todo el archivo en una única operación.

## 7. Configuración y seguridad

La contraseña de la base de datos no se encuentra escrita directamente en el código fuente.

La aplicación obtiene la contraseña mediante la variable de entorno:
DB_PASSWORD

De esta forma se evita almacenar la contraseña de MySQL directamente dentro del repositorio de GitHub.

## 8. Resultado esperado

La implementación permite modernizar los procesos legacy del Banco XYZ mediante una solución automatizada basada en Spring Batch.

Los tres Jobs permiten procesar los archivos entregados, detectar información inválida, transformar los datos necesarios, almacenar los resultados en MySQL y generar información útil para su posterior revisión o auditoría.