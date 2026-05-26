package ru.parking.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.parking.model.ParkingLot;
import ru.parking.repository.ParkingLotRepository;
import ru.parking.service.ParkingLotService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ParkingLotServiceImpl implements ParkingLotService {

    private final ParkingLotRepository parkingLotRepository;

    @Override
    public List<ParkingLot> findAll() {
        log.info("Start find all parking lots");
        return parkingLotRepository.findAll();
    }
}
