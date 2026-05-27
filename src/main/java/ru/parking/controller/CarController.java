package ru.parking.controller;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.parking.model.Car;
import ru.parking.service.CarService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cars")
@RequiredArgsConstructor
public class CarController {
    private static final Logger log = LoggerFactory.getLogger(CarController.class);

    private final CarService carService;

    // Получить все машины
    @GetMapping()
    public List<Car> getCars() {
        log.info("Start Get cars");
        return carService.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Car> getCarById(@PathVariable Long id) {
        log.info("Get car by id: {}", id);
        Car car = carService.findById(id);
        if (car == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(car);
    }

    @PostMapping
    public ResponseEntity<Car> createCar(@RequestBody Car car) {
        log.info("Create car: {}", car);
        Car created = carService.insert(car);
        return ResponseEntity.ok(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Car> updateCar(@PathVariable Long id, @RequestBody Car car) {
        log.info("Update car {}: {}", id, car);
        car.setId(id);
        carService.update(car);
        return ResponseEntity.ok(car);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCar(@PathVariable Long id) {
        log.info("Delete car: {}", id);
        // Проверяем, существует ли машина
        Car car = carService.findById(id);
        if (car == null) {
            log.warn("Автомобиль с id {} не найден", id);
            return ResponseEntity.notFound().build();
        }
        carService.softDelete(id);
        log.info("Машина {} мягко удалена успешно", id);
        return ResponseEntity.ok().build();
    }

}
