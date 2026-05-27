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
import ru.parking.dto.CreateSessionRequest;
import ru.parking.dto.PageResponse;
import ru.parking.dto.PayRequest;
import ru.parking.dto.SessionFilterRequest;
import ru.parking.model.ParkingLot;
import ru.parking.model.ParkingSession;
import ru.parking.model.Spot;
import ru.parking.service.ParkingLotService;
import ru.parking.service.SessionService;
import ru.parking.service.SpotService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/lots")
@RequiredArgsConstructor
public class ParkingLotsController {

    private static final Logger log = LoggerFactory.getLogger(ParkingLotsController.class);

    private final SessionService sessionService;
    private final ParkingLotService parkingLotService;
    private final SpotService spotService;

    // Получить все стоянки
    @GetMapping()
    public List<ParkingLot> getLots() {
        return parkingLotService.findAll();
    }

    // Получить все места на стоянке
    @GetMapping("/{lotId}/spots")
    public List<Spot> getSpots(@PathVariable Long lotId) {
        return spotService.findByLotId(lotId);
    }

    // Получить активные сессии для стоянки
    @GetMapping("/{lotId}/sessions")
    public List<ParkingSession> getActiveSessions(@PathVariable Long lotId) {
        return sessionService.findActiveByLotId(lotId);
    }

    // Получить текущую стоянку
    @GetMapping("/current")
    public ResponseEntity<ParkingLot> getCurrentLot() {
        ParkingLot lot = parkingLotService.findCurrent();
        if (lot == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(lot);
    }

    // Создать стоянку
    @PostMapping()
    public ResponseEntity<ParkingLot> createLot(@RequestBody ParkingLot lot) {
        log.info("Create lot: {}", lot);
        ParkingLot saved = parkingLotService.create(lot);
        return ResponseEntity.ok(saved);
    }

    // Обновить стоянку
    @PutMapping("/{id}")
    public ResponseEntity<ParkingLot> updateLot(@PathVariable Long id, @RequestBody ParkingLot lot) {
        log.info("Update lot {}: {}", id, lot);
        lot.setId(id);
        parkingLotService.update(lot);
        return ResponseEntity.ok(lot);
    }

    // Удалить стоянку
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLot(@PathVariable Long id) {
        log.info("Delete lot: {}", id);
        parkingLotService.delete(id);
        return ResponseEntity.ok().build();
    }

    // Установить текущую стоянку
    @PutMapping("/{id}/set-current")
    public ResponseEntity<Void> setCurrentLot(@PathVariable Long id) {
        log.info("Set current lot: {}", id);
        parkingLotService.setCurrent(id);
        return ResponseEntity.ok().build();
    }

}
