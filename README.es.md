# SmartMaintenance

Aplicación web para gestionar el **mantenimiento preventivo y correctivo** de las máquinas de pymes industriales: máquinas, averías, órdenes de trabajo, técnicos, planes preventivos e historial.

Proyecto intermodular de 2º de Desarrollo de Aplicaciones Web (IES Mutxamel, curso 2026-27).

## Arquitectura

**MVC por capas (aplicación híbrida)** con Spring Boot:

| Capa | Paquete / carpeta | Responsabilidad |
|---|---|---|
| Presentación – Vista | `src/main/resources/templates`, `static` | Plantillas Thymeleaf, CSS y JavaScript |
| Presentación – Controlador | `controllers`, `controllers/api` | Reciben la petición, llaman al servicio y eligen la vista (o devuelven JSON en `/api/**`) |
| Negocio | `services` | Reglas de negocio (RN-01…RN-17) y transacciones |
| Persistencia | `repositories` | Interfaces de Spring Data JPA; triggers y evento de MySQL en `db/` |
| Modelo | `model`, `model/enums`, `dto` | Entidades JPA, enums y DTO |
| Transversal | `config`, `security`, `exceptions` | Spring Security, login y gestión de errores |

## Cómo ejecutarlo

Requisitos: JDK 21 o superior y Docker Desktop (o un MySQL 8 local).

```bash
docker compose up -d                 # 1. Arrancar MySQL
./mvnw spring-boot:run               # 2. Arrancar la aplicación (Windows: mvnw.cmd)
# 3. (Una vez) cargar los triggers y el evento diario
docker exec -i smartmaintenance-db mysql -uroot -proot smartmaintenance < src/main/resources/db/triggers_eventos.sql
```

Abrir <http://localhost:8080>. Usuarios de prueba (contraseña `Demo1234`): `admin@`, `encargado@`, `tecnico@`, `tecnico2@`, `operario@` y `operario2@smartmaintenance.es`.

En IntelliJ IDEA: *File → Open* → seleccionar la carpeta (es un proyecto Maven) y ejecutar `SmartMaintenanceApplication`. Pruebas: `./mvnw test`.

## Estructura de carpetas

Ver el árbol comentado en [README.md](README.md#folder-structure).

## Estado

Esqueleto del proyecto (noviembre 2026). El módulo de **máquinas** está hecho de principio a fin como referencia; el resto de módulos tiene controladores y servicios provisionales que indican qué contendrán.

## Autor

Alejandro Pérez Sellers – 2º DAW, IES Mutxamel. Tutor: Rafael Emilio Reus López.
