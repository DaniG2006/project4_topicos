# Sistema de inscripciones escolares

Aplicación de escritorio en Java Swing con MySQL para registrar alumnos de primaria, secundaria y preparatoria.

## Requisitos

- JDK 21 o superior
- Maven
- MySQL 8.0 o compatible

## Preparar MySQL

Ejecuta `database/schema.sql` en MySQL Workbench o phpMyAdmin para crear la base de datos `escuela_inscripciones` y la tabla de inscripciones. Si la base de datos ya existía, las tablas de usuarios y pagos se crean automáticamente al iniciar; también puedes ejecutar `database/upgrade_auth_payments.sql`, que solo agrega esas tablas y conserva las inscripciones actuales.

## Configuración y ejecución (PowerShell)

Al iniciar se solicita la conexión técnica a MySQL y después el usuario y contraseña propios de la aplicación. Si `DB_USER` está configurado, la conexión técnica se intenta automáticamente; si no, aparece su formulario. La primera vez, el sistema permite crear la cuenta inicial de administrador. No compartas la cuenta MySQL con los operadores; para instalaciones habituales configura las variables de entorno. Estas credenciales no se guardan en archivos:

```powershell
$env:DB_USER = "tu_usuario"
$env:DB_PASSWORD = "tu_contraseña"
```

La URL predeterminada es `jdbc:mysql://localhost:3306/escuela_inscripciones?serverTimezone=UTC`; se puede sustituir con `DB_URL`. Las contraseñas de usuarios del sistema se almacenan como hashes PBKDF2, no en texto plano. Deben tener al menos 10 caracteres, con mayúscula, minúscula y número.

### Roles

- **Administrador:** gestiona usuarios, inscripciones y pagos; puede eliminar inscripciones sin pagos asociados.
- **Capturista:** registra y edita inscripciones, consulta reportes y registra pagos; no administra usuarios ni elimina inscripciones.

El administrador puede crear usuarios de ambos roles y desactivar cuentas. El sistema evita desactivar la última cuenta de administrador activa.
Solo el administrador puede anular pagos; la aplicación conserva el folio y registra el motivo, fecha y usuario que realizó la anulación.

## ¿Para qué sirve `pom.xml`?

`pom.xml` es el archivo de configuración de Maven. En este proyecto especifica:

- La identidad del proyecto (`groupId`, `artifactId` y `version`).
- La versión de Java requerida para compilar (Java 21) y la codificación UTF-8.
- Las dependencias externas: MySQL Connector/J para conectarse a MySQL y PDFBox para crear fichas PDF.
- Los plugins de compilación y ejecución, incluida la clase de inicio `mx.edu.inscripciones.Main`.

Maven lee este archivo para descargar las dependencias, compilar el código y ejecutar la aplicación con el classpath correcto. Por eso se recomienda usar `mvn compile exec:java` o la tarea de VS Code, en vez de ejecutar `Main.java` directamente.

En VS Code, ejecuta la tarea **Ejecutar inscripciones (Maven)** con `Ctrl+Shift+B`. Esto inicia la aplicación con el conector MySQL y las demás dependencias del proyecto.

También puedes ejecutarla desde PowerShell:

```powershell
& "$env:USERPROFILE\.maven\maven-3.10.2\bin\mvn.cmd" compile exec:java
```

## Funcionalidades

- Alta, consulta, modificación y eliminación de inscripciones.
- Búsqueda individual por matrícula y filtro de lista por nivel/grado.
- Ficha de inscripción consultable, imprimible y guardable como PDF desde el resumen del alumno.
- Validación de nombre, matrícula, teléfono mexicano, RFC y dirección.
- Registro de pagos parciales o completos, con saldo pendiente, folio y método (efectivo, transferencia o tarjeta).
- Recibo PDF por pago y reportes PDF de la lista filtrada de inscripciones o del historial de pagos.
- Botones monocromáticos con respuesta visual al pasar el cursor y al presionarlos.
- Cálculo de inscripción: primaria 1.º–3.º $1,500; primaria 4.º–6.º $2,000; secundaria $2,500; preparatoria $3,000.
- Taller opcional para secundaria y actividad extraescolar para preparatoria.
- Beca expresada como porcentaje de descuento sobre el monto base.
- Total de pagos recibidos y registrados.

## Pruebas automáticas

Ejecuta `mvn test` para verificar validaciones, hashing de contraseñas, cálculo de pagos, cuotas y becas. No requiere una conexión MySQL.
