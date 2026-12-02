# smartdrop-inventory-service

[![CI](https://github.com/smartdrop-w/smartdrop-inventory-service/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/smartdrop-w/smartdrop-inventory-service/actions/workflows/ci.yml)

> **SmartDrop - IoT Liquid Monitoring & Quality Management**  
> *UPC - Fundamentos de Arquitectura de Software (1ASI0657, 2026-20)*  
> *Autor Responsable:* **Angel Jose Pariona Chacca**

---

## Descripción General

Microservicio del núcleo operativo de SmartDrop. Administra tanques industriales y residenciales, dispositivos sensores IoT, registro de consumos, reglas de riego y configuración/auditoría administrativa.

## Resumen Técnico

| Dato | Valor |
| --- | --- |
| Puerto | `8082` |
| Base de datos | `drop_inventory_db` (TiDB Cloud Serverless / MySQL 8; perfil `dev` usa H2 en memoria) |
| Stack | Java 21, Spring Boot, Arquitectura Hexagonal / DDD |
| Patrones aplicados | Proxy Cache-Aside (`CachedTankReadServiceProxy`), Factory Method (`SensorNormalizerFactory` -> `UltrasonicSensorNormalizer`, `ThermalSensorNormalizer`, `PhOpticalSensorNormalizer`), Repository Adapter |
| Health Probe | `GET /api/v1/health` |
| Swagger UI / OpenAPI | `/swagger-ui/index.html` y `/v3/api-docs` |

## Endpoints Principales

- `/api/v1/inventory/tanks` (CRUD de tanques, lecturas y reposición de nivel)
- `/api/v1/inventory/devices` (registro y telemetría de sensores IoT)
- `/api/v1/inventory/consumptions` (registro e histórico de consumos por tanque)
- `/api/v1/inventory/irrigation` (configuración de automatización de riego)
- `/api/v1/administration/configs` y `/api/v1/administration/audit-logs` (parámetros globales y bitácora administrativa)

## Variables de Entorno

- `SPRING_PROFILES_ACTIVE`: `dev` (H2 en memoria, por defecto) o `mysql` (TiDB Cloud / MySQL 8).
- `SERVER_PORT` / `PORT`: puerto HTTP del servicio (por defecto `8082`).
- `DATABASE_HOST`, `DATABASE_PORT`, `DATABASE_USER`, `DATABASE_PASSWORD`, `DATABASE_USE_SSL`, `JPA_DDL_AUTO`: conexión a MySQL / TiDB Cloud.
- `REDIS_HOST`, `REDIS_PORT`: parámetros opcionales para caché distribuido.

## Ejecución Local, Docker y Pruebas

```powershell
# 1. Arranque local con perfil dev (H2 en memoria)
./mvnw spring-boot:run

# 2. Pruebas unitarias y de integración
./mvnw -B test

# 3. Construcción de imagen Docker
docker build -t smartdrop-inventory-service:v1.2.0 .
```

## Decisiones Arquitectónicas y Desviaciones (v1.2)

- `CachedTankReadServiceProxy` implementa Cache-Aside usando `ConcurrentHashMap` con lectura atómica e invalidación por usuario (`evictUserCache()`), evitando requerir un servidor Redis dedicado dentro de la VM mientras se mantiene la abstracción desacoplada.
- `SensorNormalizerFactory` cubre los 3 tipos de sensor del dominio (`UltrasonicSensorNormalizer`, `ThermalSensorNormalizer`, `PhOpticalSensorNormalizer`), unificando la normalización de telemetría.
