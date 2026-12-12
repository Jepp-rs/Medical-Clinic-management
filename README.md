# Medical-Clinic-management

A desktop application developed in **Java** using **Swing** for the user interface and **Maven** for build and dependency management, featuring user login, role-based access control, **MariaDB** persistence, and full CRUD operations for patients, doctors, and appointments.

## Features

- **Authentication and role control:** User login and role-based permission/view handling.
- **Swing desktop UI:** Desktop forms and windows for authentication, record management, and appointment scheduling.
- **Patient management:** Create, edit, and delete patient records.
- **Doctor management:** Create, edit, and delete medical staff records.
- **Appointment management:** Create, edit, and delete medical appointments.
- **MariaDB persistence:** Relational database storage and querying via **MariaDB**.

## Development Environment

- **Language / Runtime:** Java (`OpenJDK 21.0.12.1`, `2026-08-18`, 64-Bit Server VM)
- **GUI Framework:** Java Swing
- **Build Tool:** Apache Maven
- **IDE:** Apache NetBeans IDE `32`
- **Database:** MariaDB
- **Operating System:** Debian GNU/Linux (`6.12.113+deb13-amd64`, `UTF-8`, `es_AR`)

## Prerequisites

1. **Java JDK 21** (OpenJDK 21 or compatible) installed and configured.
2. **Apache Maven** (bundled with NetBeans or installed on the system).
3. **Apache NetBeans IDE 32** with Maven and Java Swing support.
4. **MariaDB** server running and accessible.
5. MariaDB/MySQL **JDBC driver** dependency declared in `pom.xml`.

## Setup and Running

1. **Clone the repository:**
   ```bash
   git clone [https://github.com/Jepp-rs/Medical-Clinic-management.git](https://github.com/Jepp-rs/Medical-Clinic-management.git)
   cd Medical-Clinic-management
