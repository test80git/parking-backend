package ru.parking.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.parking.model.ParkingLot;
import ru.parking.repository.ParkingLotRepository;
import ru.parking.service.ParkingLotService;
import ru.parking.service.SpotService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ParkingLotServiceImpl implements ParkingLotService {

    private final ParkingLotRepository parkingLotRepository;
    private final SpotService spotService;


    @Override
    public List<ParkingLot> findAll() {
        log.info("Start find all parking lots");
        return parkingLotRepository.findAll();
    }

    @Override
    public ParkingLot findById(Long id) {
        log.info("Start Find parking lot by id: {}", id);
        return parkingLotRepository.findById(id);
    }

    @Override
    @Transactional
    public ParkingLot create(ParkingLot lot) {
        log.info("Start Create parking lot: {}", lot);

        // Сохраняем стоянку
        ParkingLot saved = parkingLotRepository.save(lot);

        // Генерируем места (A1, A2, ...)
        spotService.generateSpots(saved.getId(), saved.getRowsCount(), saved.getColsCount());

        return saved;
    }


    @Override
    @Transactional
    public void update(ParkingLot lot) {
        log.info("Update parking lot: {}", lot);
        parkingLotRepository.update(lot);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        log.info("Delete parking lot: {}", id);
        // Мягкое удаление стоянки
        parkingLotRepository.softDelete(id);
        // Мягкое удаление мест
        spotService.softDeleteByLotId(id);
    }

    @Override
    @Transactional
    public void setCurrent(Long id) {
        log.info("Set current parking lot: {}", id);
        parkingLotRepository.setCurrent(id);
    }

    @Override
    public ParkingLot findCurrent() {
        log.info("Find current parking lot");
        return parkingLotRepository.findCurrent();
    }
}
