package ru.parking.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.parking.dto.OwnerWithCarsDto;
import ru.parking.model.Car;
import ru.parking.model.Owner;
import ru.parking.repository.OwnerRepository;
import ru.parking.service.CarService;
import ru.parking.service.OwnerService;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class OwnerServiceImpl implements OwnerService {
    private final OwnerRepository ownerRepository;
    private final CarService carService;

    @Override
    public List<Owner> findAll() {
        log.info("Start findAll");
        return ownerRepository.findAll();
    }

    @Override
    @Transactional(rollbackFor = Exception.class,
            timeout = 10)
    public Owner findOrCreate(String fullName, String phone) {
        log.info("Start findOrCreate by fullName : {} , phone : {}", fullName, phone);
        Owner existingOwner = ownerRepository.findByPhone(phone);
        if (existingOwner != null) {
            ownerRepository.update(phone, fullName);
            existingOwner.setFullName(fullName);
            return existingOwner;
        } else {
            return ownerRepository.insert(fullName, phone);
        }
    }

    @Override
    public List<Owner> searchByFullName(String query) {
        return ownerRepository.searchByFullName(query);
    }

    @Override
    public List<OwnerWithCarsDto> findAllNotDeleted() {
        List<Owner> owners = ownerRepository.findAllNotDeleted();
        if (owners.isEmpty()) {
            return List.of();
        }
        // 2. Получаем ID всех владельцев
        List<Long> ownerIds = owners.stream()
                .map(Owner::getId)
                .toList();
        // 3. Один запрос для получения всех машин всех владельцев
        List<Car> allCars = carService.findByOwnerIds(ownerIds);
        log.info("Машины для клиента: {}", allCars);
        // 4. Группируем машины по ownerId
        Map<Long, List<Car>> carsByOwnerId = allCars.stream()
                .collect(Collectors.groupingBy(Car::getOwnerId));

        // 5. Собираем результат
        return owners.stream().map(owner -> {
            OwnerWithCarsDto dto = new OwnerWithCarsDto();
            dto.setOwner(owner);
            dto.setCars(carsByOwnerId.getOrDefault(owner.getId(), List.of()));
            return dto;
        }).collect(Collectors.toList());

    }

    @Override
    public Owner findById(Long id) {
        return ownerRepository.findById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void softDelete(Long id) {
        ownerRepository.softDelete(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Owner owner) {
        ownerRepository.update(owner);
    }

}
