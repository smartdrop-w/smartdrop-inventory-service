package com.smart.drop.inventory.config;

import com.smart.drop.administration.infrastructure.persistence.jpa.entities.AdminUserEntity;
import com.smart.drop.administration.infrastructure.persistence.jpa.entities.AuditLogEntity;
import com.smart.drop.administration.infrastructure.persistence.jpa.entities.SystemConfigEntity;
import com.smart.drop.administration.infrastructure.persistence.jpa.repositories.AdminUserJpaRepository;
import com.smart.drop.administration.infrastructure.persistence.jpa.repositories.AuditLogJpaRepository;
import com.smart.drop.administration.infrastructure.persistence.jpa.repositories.SystemConfigJpaRepository;
import com.smart.drop.inventory.infrastructure.persistence.jpa.entities.SensorDeviceEntity;
import com.smart.drop.inventory.infrastructure.persistence.jpa.entities.TankEntity;
import com.smart.drop.inventory.infrastructure.persistence.jpa.repositories.SensorDeviceJpaRepository;
import com.smart.drop.inventory.infrastructure.persistence.jpa.repositories.TankJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class InventoryDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InventoryDataInitializer.class);

    private final TankJpaRepository tankRepository;
    private final SensorDeviceJpaRepository deviceRepository;
    private final SystemConfigJpaRepository configRepository;
    private final AuditLogJpaRepository auditLogRepository;
    private final AdminUserJpaRepository adminUserRepository;

    public InventoryDataInitializer(
            TankJpaRepository tankRepository,
            SensorDeviceJpaRepository deviceRepository,
            SystemConfigJpaRepository configRepository,
            AuditLogJpaRepository auditLogRepository,
            AdminUserJpaRepository adminUserRepository
    ) {
        this.tankRepository = tankRepository;
        this.deviceRepository = deviceRepository;
        this.configRepository = configRepository;
        this.auditLogRepository = auditLogRepository;
        this.adminUserRepository = adminUserRepository;
    }

    @Override
    public void run(String... args) {
        seedTanksAndDevices();
        seedAdministrationData();
    }

    private void seedTanksAndDevices() {
        if (tankRepository.count() > 0) {
            log.info("[Inventory Service] Semillero de tanques omitido: Ya existen registros.");
            return;
        }

        log.info("[Inventory Service] Sembrando tanques y sensores de prueba...");

        // Tanques (userId: 1 = Residencial, 2 = Cervecero)
        tankRepository.save(createTank(1, "Cisterna Principal Residencial", 1000, 820));
        tankRepository.save(createTank(1, "Tanque Elevado Azotea", 600, 410));

        tankRepository.save(createTank(2, "Fermentador Cónico Ale #1", 500, 480));
        tankRepository.save(createTank(2, "Tanque de Agua Helada (HLT)", 1200, 950));
        tankRepository.save(createTank(2, "Tanque Maduración Lager #2", 800, 640));

        // Dispositivos Sensores
        deviceRepository.save(createDevice(1, "Sensor Ultrasónico HC-SR04 Cisterna", "Techo / Cisterna Residencial", "0.0 L/min", "180 L", 94, "ONLINE"));
        deviceRepository.save(createDevice(1, "Caudalímetro YF-S201 Azotea", "Tubería Subida Azotea", "0.8 L/min", "145 L", 88, "ONLINE"));

        deviceRepository.save(createDevice(2, "Sonda Térmica Digital PT100 Fermentador", "Planta Fermentación Bohórquez", "1.2 L/min", "480 L", 100, "ONLINE"));
        deviceRepository.save(createDevice(2, "Sensor Ultrasónico JSN-SR04T HLT", "Sala Cocción Bohórquez", "3.4 L/min", "920 L", 91, "ONLINE"));
        deviceRepository.save(createDevice(2, "Sonda pH/Térmica Industrial Lager #2", "Bodega Fría Bohórquez", "0.4 L/min", "210 L", 76, "ONLINE"));

        log.info("[Inventory Service] Sembrado completado: 5 tanques y 5 dispositivos creados.");
    }

    private void seedAdministrationData() {
        AdminUserEntity adminUser = null;
        if (adminUserRepository.count() == 0) {
            AdminUserEntity admin = new AdminUserEntity();
            admin.setUsername("Marco Ochante");
            admin.setEmail("admin@smartdrop.io");
            admin.setRole("ROLE_ADMIN");
            admin.setCreatedAt(LocalDateTime.now());
            admin.setUpdatedAt(LocalDateTime.now());
            adminUser = adminUserRepository.save(admin);
        } else {
            adminUser = adminUserRepository.findAll().stream().findFirst().orElse(null);
        }

        if (configRepository.count() == 0) {
            configRepository.save(createConfig("TELEMETRY_SAMPLE_INTERVAL_SECONDS", "300"));
            configRepository.save(createConfig("NIGHT_LEAK_THRESHOLD_LPH", "15.0"));
            configRepository.save(createConfig("THERMAL_MAX_CELSIUS", "20.5"));
            configRepository.save(createConfig("HEARTBEAT_OFFLINE_MINUTES", "15"));
            configRepository.save(createConfig("TWO_FACTOR_OTP_TTL_SECONDS", "300"));
            log.info("[Inventory Service] Sembradas 5 configuraciones globales iniciales.");
        }

        if (auditLogRepository.count() == 0 && adminUser != null) {
            auditLogRepository.save(createAuditLog(adminUser, "SYSTEM_BOOTSTRAP", "Inicialización de parámetros globales de telemetría y umbrales IoT."));
            auditLogRepository.save(createAuditLog(adminUser, "VERIFY_RBAC_POLICY", "Validación de políticas ROLE_ADMIN, ROLE_BREWER y ROLE_USER."));
            auditLogRepository.save(createAuditLog(adminUser, "DEPLOY_CLOUD_SYNC", "Sincronización de inventario con clúster TiDB Cloud Serverless."));
            log.info("[Inventory Service] Sembrados 3 registros de auditoría iniciales.");
        }
    }

    private TankEntity createTank(int userId, String name, int capacity, int current) {
        TankEntity tank = new TankEntity();
        tank.setUserId(userId);
        tank.setName(name);
        tank.setCapacity(capacity);
        tank.setCurrent(current);
        return tank;
    }

    private SensorDeviceEntity createDevice(int userId, String name, String location, String flow, String daily, int battery, String status) {
        SensorDeviceEntity device = new SensorDeviceEntity();
        device.setUserId(userId);
        device.setName(name);
        device.setLocation(location);
        device.setFlow(flow);
        device.setDaily(daily);
        device.setBattery(battery);
        device.setStatus(status);
        return device;
    }

    private SystemConfigEntity createConfig(String key, String value) {
        SystemConfigEntity config = new SystemConfigEntity();
        config.setParameterKey(key);
        config.setParameterValue(value);
        config.setCreatedAt(LocalDateTime.now());
        config.setUpdatedAt(LocalDateTime.now());
        return config;
    }

    private AuditLogEntity createAuditLog(AdminUserEntity admin, String action, String description) {
        AuditLogEntity logEntity = new AuditLogEntity();
        logEntity.setAdmin(admin);
        logEntity.setAction(action);
        logEntity.setTimestamp(LocalDateTime.now());
        logEntity.setDescription(description);
        logEntity.setCreatedAt(LocalDateTime.now());
        logEntity.setUpdatedAt(LocalDateTime.now());
        return logEntity;
    }
}
