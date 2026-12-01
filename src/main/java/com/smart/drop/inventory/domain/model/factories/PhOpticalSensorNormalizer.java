package com.smart.drop.inventory.domain.model.factories;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Normalizador concreto para sensores ópticos / electrodos de pH.
 * Convierte lecturas en milivoltios (Nernst a 25°C: ~59.16 mV/pH) o pH directo a escala canónica 0.0-14.0.
 */
@Component
public class PhOpticalSensorNormalizer implements ISensorDataNormalizer {

    @Override
    public NormalizedTelemetryReading normalize(RawSensorPayload rawPayload) {
        double raw = rawPayload.rawValue();
        double ph = ("MV".equalsIgnoreCase(rawPayload.unit()) || "MILLIVOLTS".equalsIgnoreCase(rawPayload.unit()))
                ? 7.0 - (raw / 59.16)
                : raw;

        double clampedPh = Math.max(0.0, Math.min(14.0, Math.round(ph * 100.0) / 100.0));
        LocalDateTime ts = LocalDateTime.ofInstant(
                Instant.ofEpochMilli(rawPayload.epochTimestamp() > 0 ? rawPayload.epochTimestamp() : System.currentTimeMillis()),
                ZoneId.systemDefault()
        );

        return new NormalizedTelemetryReading(
                rawPayload.sensorId(),
                SensorType.PH_OPTICAL,
                clampedPh,
                "PH",
                "WATER_PH",
                ts
        );
    }

    @Override
    public SensorType getSupportedType() {
        return SensorType.PH_OPTICAL;
    }
}
