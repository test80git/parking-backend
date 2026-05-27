package ru.parking.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.parking.model.Car;
import ru.parking.repository.CarRepository;
import ru.parking.service.CarService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CarServiceImpl implements CarService {

    private final CarRepository carRepository;

    @Override
    public List<Car> findAll() {
        log.info("Start Find all cars");
        return carRepository.findAll();
    }

    @Override
    public Car findById(Long id) {
        log.info("Find car by id: {}", id);
        return carRepository.findById(id);
    }

    @Override
    @Transactional
    public Car saveOrUpdate(String plateNumber, String brand, Long ownerId) {
        log.info("Start save or update car : {}", plateNumber);
        Car existing = carRepository.findByPlateNumber(plateNumber);

        if (existing != null) {
            // Обновляем существующую
            carRepository.update(plateNumber, brand, ownerId);
            existing.setBrand(brand);
            existing.setOwnerId(ownerId);
            return existing;
        } else {
            // Создаём новую
            return carRepository.insert(plateNumber, brand, ownerId);
        }
    }

    @Override
    public List<Car> findByOwnerId(Long ownerId) {
        return carRepository.findByOwnerId(ownerId);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        carRepository.softDelete(id);
    }

    @Override
    @Transactional
    public void update(Car car) {
        carRepository.update(car);
    }

    @Override
    @Transactional
    public Car insert(Car car) {
        return carRepository.insert(car);
    }

    @Override
    public List<Car> findByOwnerIds(List<Long> ownerIds) {
        log.info("Find cars by owner ids: {}", ownerIds);
        if (ownerIds == null || ownerIds.isEmpty()) {
            return List.of();
        }
        return carRepository.findByOwnerIds(ownerIds);
    }

}
