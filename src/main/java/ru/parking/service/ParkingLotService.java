package ru.parking.service;

import ru.parking.model.ParkingLot;

import java.util.List;

public interface ParkingLotService {
    List<ParkingLot> findAll();

    ParkingLot findById(Long id);
    ParkingLot create(ParkingLot lot);
    void update(ParkingLot lot);
    void delete(Long id);
    void setCurrent(Long id);
    ParkingLot findCurrent();
}
