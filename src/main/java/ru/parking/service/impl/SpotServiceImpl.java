package ru.parking.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.parking.model.Spot;
import ru.parking.repository.SpotRepository;
import ru.parking.service.SpotService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class SpotServiceImpl implements SpotService {
    private final SpotRepository spotRepository;

    @Override
    public List<Spot> findByLotId(Long lotId) {
        log.info("Start Find Spot by LotId: {}", lotId);
        return spotRepository.findByLotId(lotId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class,
            timeout = 10)
    public void updateSpotStatus(Long spotId, String status) {
        log.info("Start Update Spot by id: {}, Status: {}", spotId, status);
        spotRepository.updateSpotStatus(spotId, status);
    }

    @Override
    public void generateSpots(Long lotId, int rows, int cols) {
        log.info("Start generate Spots with lotId: {}, rows: {}, cols: {}", lotId, rows, cols);
        spotRepository.generateSpots(lotId, rows, cols);
    }

    @Override
    public void softDeleteByLotId(Long lotId) {
        log.info("Start Delete Spot by lotId: {}", lotId);
        spotRepository.softDeleteByLotId(lotId);
    }

}
