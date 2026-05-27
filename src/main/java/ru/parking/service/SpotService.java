package ru.parking.service;

import ru.parking.model.Spot;

import java.util.List;

public interface SpotService {
    List<Spot> findByLotId(Long lotId);

    void updateSpotStatus(Long spotId, String status);

    void generateSpots(Long lotId, int rows, int cols);

    void softDeleteByLotId(Long lotId);
}
