package com.smart.drop.inventory.application.services;

import com.smart.drop.inventory.domain.model.entities.Tank;
import com.smart.drop.inventory.domain.model.repositories.TankRepository;
import com.smart.drop.inventory.infrastructure.persistence.jpa.entities.TankEntity;
import com.smart.drop.inventory.infrastructure.persistence.proxy.TankReadService;
import com.smart.drop.inventory.interfaces.rest.dto.TankStatusResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class TankService {

    private final TankRepository tankRepository;
    private final TankReadService tankReadService;

    public TankService(TankRepository tankRepository) {
        this(tankRepository, null);
    }

    @Autowired
    public TankService(TankRepository tankRepository, TankReadService tankReadService) {
        this.tankRepository = tankRepository;
        this.tankReadService = tankReadService;
    }

    public Tank createTank(Integer userId, String name, Integer capacity, Integer current) {
        Tank saved = tankRepository.save(Tank.create(userId, name, capacity, current));
        if (tankReadService != null) {
            tankReadService.evictUserCache(userId);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public Optional<Tank> getById(Integer tankId) {
        if (tankReadService != null) {
            return tankReadService.findTankById(tankId).map(this::toDomain);
        }
        return tankRepository.findById(tankId);
    }

    @Transactional(readOnly = true)
    public List<Tank> getByUserId(Integer userId) {
        if (tankReadService != null) {
            return tankReadService.findTanksByUserId(userId).stream().map(this::toDomain).toList();
        }
        return tankRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<Tank> getAll() {
        return tankRepository.findAll();
    }

    public Tank updateTank(Integer tankId, String name, Integer capacity, Integer current) {
        Tank existing = tankRepository.findById(tankId)
                .orElseThrow(() -> new IllegalArgumentException("Tank not found: " + tankId));

        Tank saved = tankRepository.save(new Tank(existing.tankId(), existing.userId(), name, capacity, current));
        evict(tankId, existing.userId());
        return saved;
    }

    public Tank replenish(Integer tankId) {
        Tank existing = tankRepository.findById(tankId)
                .orElseThrow(() -> new IllegalArgumentException("Tank not found: " + tankId));

        Tank saved = tankRepository.save(new Tank(
                existing.tankId(), existing.userId(), existing.name(), existing.capacity(), existing.capacity()
        ));
        evict(tankId, existing.userId());
        return saved;
    }

    @Transactional(readOnly = true)
    public TankStatusResponse getTankStatus(Integer tankId) {
        Tank tank = getById(tankId)
                .orElseThrow(() -> new IllegalArgumentException("Tank not found: " + tankId));

        double percentage = 0.0;
        if (tank.capacity() != null && tank.capacity() > 0 && tank.current() != null) {
            percentage = Math.round(((double) tank.current() / (double) tank.capacity()) * 1000.0) / 10.0;
        }

        boolean isCritical = percentage < 15.0;
        boolean isLow = percentage < 30.0;
        String status = isCritical ? "CRITICAL" : isLow ? "LOW" : (percentage >= 95.0 ? "FULL" : "NORMAL");

        return new TankStatusResponse(
                tank.tankId(), tank.name(), tank.capacity(), tank.current(),
                percentage, status, isLow, isCritical, LocalDateTime.now()
        );
    }

    public void deleteById(Integer tankId) {
        tankRepository.deleteById(tankId);
        if (tankReadService != null) {
            tankReadService.evictCache(tankId);
        }
    }

    private void evict(Integer tankId, Integer userId) {
        if (tankReadService != null) {
            tankReadService.evictCache(tankId);
            tankReadService.evictUserCache(userId);
        }
    }

    private Tank toDomain(TankEntity entity) {
        return new Tank(entity.getTankId(), entity.getUserId(), entity.getName(), entity.getCapacity(), entity.getCurrent());
    }
}
