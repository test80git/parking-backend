package ru.parking.controller;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.parking.dto.OwnerRequest;
import ru.parking.dto.OwnerWithCarsDto;
import ru.parking.model.Car;
import ru.parking.model.Owner;
import ru.parking.service.CarService;
import ru.parking.service.OwnerService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/clients")
@RequiredArgsConstructor
public class ClientController {

    private static final Logger log = LoggerFactory.getLogger(ClientController.class);

    private final OwnerService ownerService;
    private final CarService carService;

    // Получить всех клиентов (владельцев) с их машинами
    @GetMapping
    public List<OwnerWithCarsDto> getAllClients() {
        log.info("Get all clients");
        List<Owner> owners = ownerService.findAllNotDeleted();

        return owners.stream().map(owner -> {
            OwnerWithCarsDto dto = new OwnerWithCarsDto();
            dto.setOwner(owner);
            dto.setCars(carService.findByOwnerId(owner.getId()));
            return dto;
        }).toList();
    }

    // Получить клиента по ID
    @GetMapping("/{id}")
    public ResponseEntity<OwnerWithCarsDto> getClientById(@PathVariable Long id) {
        log.info("Get client by id: {}", id);
        Owner owner = ownerService.findById(id);
        if (owner == null) {
            return ResponseEntity.notFound().build();
        }

        OwnerWithCarsDto dto = new OwnerWithCarsDto();
        dto.setOwner(owner);
        dto.setCars(carService.findByOwnerId(owner.getId()));
        return ResponseEntity.ok(dto);
    }

    // Создать клиента с машинами
    @PostMapping
    public ResponseEntity<OwnerWithCarsDto> createClient(@RequestBody OwnerRequest request) {
        log.info("Create client: {}", request);

        // Сохраняем владельца
        Owner owner = ownerService.findOrCreate(
                request.getOwner().getFullName(),
                request.getOwner().getPhone()
        );

        // Сохраняем машины
        for (Car car : request.getCars()) {
            car.setOwnerId(owner.getId());
            carService.insert(car);
        }

        OwnerWithCarsDto dto = new OwnerWithCarsDto();
        dto.setOwner(owner);
        dto.setCars(carService.findByOwnerId(owner.getId()));
        return ResponseEntity.ok(dto);
    }

    // Обновить клиента
    @PutMapping("/{id}")
    public ResponseEntity<Owner> updateClient(@PathVariable Long id, @RequestBody Owner owner) {
        log.info("Update client: {}", owner);
        owner.setId(id);
        ownerService.update(owner);
        return ResponseEntity.ok(owner);
    }

    // Удалить клиента (мягко)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteClient(@PathVariable Long id) {
        log.info("Delete client: {}", id);
        ownerService.softDelete(id);
        return ResponseEntity.ok().build();
    }

}
