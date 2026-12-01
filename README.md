# SmartMaintenance

Web application to manage **preventive and corrective maintenance** of industrial machines in small and medium-sized companies: machines, breakdown reports, work orders, technicians, preventive plans and maintenance history.

> Versión en español: [README.es.md](README.es.md)

Final project of the Web Application Development vocational course (2º DAW, IES Mutxamel, 2026-27).

## Architecture

**Layered MVC (hybrid application)** with Spring Boot:

| Layer | Package / folder | Responsibility |
|---|---|---|
| Presentation – View | `src/main/resources/templates`, `static` | Thymeleaf templates, CSS and JavaScript |
| Presentation – Controller | `controllers`, `controllers/api` | Receive HTTP requests, call services, choose the view (or return JSON in `/api/**`) |
| Business | `services` | Business rules (RN-01…RN-17), transactions |
| Persistence | `repositories` | Spring Data JPA interfaces; MySQL triggers and a daily event in `db/` |
| Model | `model`, `model/enums`, `dto` | JPA entities, enums and DTOs shared by all layers |
| Cross-cutting | `config`, `security`, `exceptions` | Spring Security, login, global error handling |

Request flow: browser → Spring Security → `@Controller` → `@Service` → `@Repository` → MySQL → back to the controller → Thymeleaf view → HTML.

## Tech stack

Java 21 · Spring Boot 4.1 (Web MVC, Thymeleaf, Data JPA, Security, Validation) · Lombok · MySQL 8.4 · HTML5, own CSS (no Bootstrap) and JavaScript · Maven · Docker Compose.

## How to run

Requirements: JDK 21 or later, Docker Desktop (or a local MySQL 8 server).

```bash
# 1. Start MySQL
docker compose up -d

# 2. Run the application (Windows: mvnw.cmd)
./mvnw spring-boot:run

# 3. (Once) load the MySQL triggers and the daily event
docker exec -i smartmaintenance-db mysql -uroot -proot smartmaintenance < src/main/resources/db/triggers_eventos.sql
```

Open <http://localhost:8080>. Demo users (password `Demo1234`):

| Email | Role |
|---|---|
| admin@smartmaintenance.es | Administrator |
| encargado@smartmaintenance.es | Maintenance manager |
| tecnico@smartmaintenance.es, tecnico2@smartmaintenance.es | Technician |
| operario@smartmaintenance.es, operario2@smartmaintenance.es | Operator |

In IntelliJ IDEA: *File → Open* → select the folder (it is a Maven project) and run `SmartMaintenanceApplication`.

Tests: `./mvnw test`.

## Folder structure

```
SmartMaintenance/
├── pom.xml                      Maven dependencies
├── docker-compose.yml           MySQL for development
├── README.md / README.es.md
└── src/
    ├── main/java/com/smartmaintenance/
    │   ├── SmartMaintenanceApplication.java
    │   ├── config/              SecurityConfig (routes allowed per role)
    │   ├── controllers/         @Controller classes (one per module)
    │   │   └── api/             @RestController classes (JSON for the dashboard charts)
    │   ├── dto/                 Form and API objects (MaquinaDTO, ResumenDTO)
    │   ├── exceptions/          Custom exceptions + GlobalExceptionHandler
    │   ├── model/               JPA entities
    │   │   └── enums/           Rol, EstadoOrden, Prioridad, Periodicidad...
    │   ├── repositories/        Spring Data JPA repositories
    │   ├── security/            UsuarioDetailsService (login from the database)
    │   └── services/            Business logic
    ├── main/resources/
    │   ├── application.properties
    │   ├── data.sql             Demo data
    │   ├── db/                  MySQL triggers and scheduled event
    │   ├── static/css, js, img  Front-end assets
    │   └── templates/           Thymeleaf views (one folder per module, error pages)
    └── test/java/...            Unit tests
```

## Status

Project skeleton (November 2026). The **machines** module is implemented end to end as the reference for the rest; the other modules have placeholder controllers and services describing what they will contain.

## Author

Alejandro Pérez Sellers – 2º DAW, IES Mutxamel. Tutor: Rafael Emilio Reus López.
