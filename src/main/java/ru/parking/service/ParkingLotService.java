package ru.parking.service;

import ru.parking.model.ParkingLot;

import java.util.List;

public interface ParkingLotService {
    List<ParkingLot> findAll();
}
