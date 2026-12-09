# Sistema de inscripciones escolares

Aplicación de escritorio en Java Swing con MySQL para registrar alumnos de primaria, secundaria y preparatoria.

## Requisitos

- JDK 21 o superior
- Maven
- MySQL 8.0 o compatible

## Preparar MySQL

Ejecuta el script `database/schema.sql` en MySQL Workbench o desde el cliente de MySQL. Crea la base de datos `escuela_inscripciones` y la tabla de inscripciones.

## Configuración y ejecución (PowerShell)

Al iniciar, la aplicación pedirá el usuario y la contraseña de MySQL si no están configurados. Las credenciales se usan solo durante esa ejecución y no se guardan en archivos. También puedes configurarlas en la terminal:

```powershell
$env:DB_USER = "tu_usuario"
$env:DB_PASSWORD = "tu_contraseña"
```

La URL predeterminada es `jdbc:mysql://localhost:3306/escuela_inscripciones?serverTimezone=UTC`. Se puede sustituir con la variable opcional `DB_URL`. La aplicación verifica la conexión antes de abrir la ventana principal.

En VS Code, ejecuta la tarea **Ejecutar inscripciones (Maven)** con `Ctrl+Shift+B`. Esto inicia la aplicación con el conector MySQL y las demás dependencias del proyecto.

También puedes ejecutarla desde PowerShell:

```powershell
& "$env:USERPROFILE\.maven\maven-3.10.2\bin\mvn.cmd" compile exec:java
```

## Funcionalidades

- Alta, consulta, modificación y eliminación de inscripciones.
- Búsqueda individual por matrícula y filtro de lista por nivel/grado.
- Ficha de inscripción consultable, imprimible y guardable como PDF desde el resumen del alumno.
- Botones monocromáticos con respuesta visual al pasar el cursor y al presionarlos.
- Cálculo de inscripción: primaria 1.º–3.º $1,500; primaria 4.º–6.º $2,000; secundaria $2,500; preparatoria $3,000.
- Taller opcional para secundaria y actividad extraescolar para preparatoria.
- Beca expresada como porcentaje de descuento sobre el monto base.
- Total de ingresos acumulados con base en los montos de inscripción después de aplicar becas.
