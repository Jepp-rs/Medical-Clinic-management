# Medical-Clinic-management

Aplicación de escritorio desarrollada en **Java** con interfaz gráfica en **Swing**, inicio de sesión, control de roles, persistencia en **MariaDB** y operaciones CRUD completas para pacientes, médicos y turnos.

## Funcionalidades

- **Autenticación y control de roles:** Inicio de sesión y restricción/habilitación de vistas y acciones según el rol del usuario.
- **Interfaz gráfica en Swing:** Ventanas y formularios de escritorio para login, gestión de registros y asignación de turnos.
- **Gestión de pacientes:** Alta, edición y eliminación de pacientes.
- **Gestión de médicos:** Alta, edición y eliminación de profesionales médicos.
- **Gestión de turnos:** Creación, edición y eliminación de turnos médicos.
- **Persistencia en MariaDB:** Almacenamiento y consulta de datos en base de datos relacional.

## Entorno de desarrollo

- **Lenguaje / Runtime:** Java (`OpenJDK 21.0.12.1`, `2026-08-18`, 64-Bit Server VM)
- **Interfaz gráfica:** Java Swing
- **IDE:** Apache NetBeans IDE `32`
- **Base de datos:** MariaDB
- **Sistema operativo:** Debian GNU/Linux (`6.12.113+deb13-amd64`, `UTF-8`, `es_AR`)

## Requisitos previos

1. **Java JDK 21** (OpenJDK 21 o compatible) instalado y configurado.
2. **Apache NetBeans IDE 32** con soporte para proyectos Java y formularios Swing.
3. **MariaDB** instalado y en ejecución.
4. Driver **JDBC** para MariaDB/MySQL agregado a las librerías o dependencias del proyecto.

## Puesta en marcha

1. **Clonar el repositorio:**
   ```bash
   git clone [https://github.com/Jepp-rs/Medical-Clinic-management.git](https://github.com/Jepp-rs/Medical-Clinic-management.git)
   cd Medical-Clinic-management
