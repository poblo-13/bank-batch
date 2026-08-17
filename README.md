Banco XYZ - Procesos Batch

Proyecto desarrollado con Spring Batch para modernizar tres procesos legacy del Banco XYZ:
- Reporte de transacciones diarias.
- Cálculo de intereses mensuales.
- Generación de estados de cuenta anuales.

Los datos son leídos desde archivos CSV, validados y transformados mediante Spring Batch y posteriormente almacenados en una base de datos MySQL.

Tecnologías utilizadas
- Java 21
- Spring Boot 4.0.7
- Spring Batch
- Spring Data JPA
- MySQL
- Maven

Estructura del proyecto
src/main/java/com/bancoxyz/batch
├── config
├── model
├── processor
├── repository
└── BankBatchApplication.java

src/main/resources/data
├── transacciones.csv
├── intereses.csv
└── cuentas_anuales.csv

Los Jobs implementados son:
- transaccionesJob
- interesesJob
- cuentasAnualesJob

El reporte anual se genera en:
- output/reporte_anual_auditoria.csv

Base de datos

Crear la base de datos MySQL:
CREATE DATABASE bank_batch_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

Antes de ejecutar el proyecto se debe configurar la contraseña de MySQL:
- $env:DB_PASSWORD="CONTRASEÑA_MYSQL"

Ejecución

Transacciones diarias:
- .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.batch.job.name=transaccionesJob ejecucion=1"

Intereses mensuales:
- .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.batch.job.name=interesesJob ejecucion=1"

Estados de cuenta anuales:
- .\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--spring.batch.job.name=cuentasAnualesJob ejecucion=1"

Para volver a ejecutar un Job se debe cambiar el valor del parámetro ejecucion.