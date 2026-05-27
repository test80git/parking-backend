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
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ParkingController {

    private static final Logger log = LoggerFactory.getLogger(ParkingController.class);

    private final SessionService sessionService;
    private final ParkingLotService parkingLotService;
    private final SpotService spotService;

    // Получить все стоянки
    @GetMapping("/lots")
    public List<ParkingLot> getLots() {
        return parkingLotService.findAll();
    }

    // Получить все места на стоянке
    @GetMapping("/lots/{lotId}/spots")
    public List<Spot> getSpots(@PathVariable Long lotId) {
        return spotService.findByLotId(lotId);
    }

    // Получить активные сессии для стоянки
    @GetMapping("/lots/{lotId}/sessions")
    public List<ParkingSession> getActiveSessions(@PathVariable Long lotId) {
        return sessionService.findActiveByLotId(lotId);
    }

    // Получить активную сессию по ID места
    @GetMapping("/spots/{spotId}/active-session")
    public ResponseEntity<ParkingSession> getActiveSessionBySpot(@PathVariable Long spotId) {
        ParkingSession session = sessionService.findActiveBySpotId(spotId);
        if (session == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(session);
    }

    // Создать новую сессию (занять место)
    @PostMapping("/sessions")
    public ResponseEntity<?> createSession(@RequestBody CreateSessionRequest request) {
        log.info("Получен запрос: {}", request);
        try {
            ParkingSession saved = sessionService.createSession(request);
            return ResponseEntity.ok(saved);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }


    // Оплатить сессию
    @PutMapping("/sessions/pay")
    public ResponseEntity<Void> paySession(@RequestBody PayRequest request) {
        sessionService.paySession(request.getSessionId());
        return ResponseEntity.ok().build();
    }

    @PutMapping("/sessions/{sessionId}")
    public ResponseEntity<?> updateSession(@PathVariable Long sessionId, @RequestBody CreateSessionRequest request) {
        log.info("Обновление сессии {}: {}", sessionId, request);

        try {
            ParkingSession updated = sessionService.updateSession(sessionId, request);
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }

    // Освободить место (удалить сессию)
    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<Void> deleteSession(@PathVariable Long sessionId) {
        sessionService.deleteSession(sessionId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/spots/{spotId}/sessions")
    public ResponseEntity<List<ParkingSession>> getAllSpotSessions(@PathVariable Long spotId) {
        log.info("Start get all Spot Sessions by id {}", spotId);
        List<ParkingSession> sessions = sessionService.findAllBySpotId(spotId);
        return ResponseEntity.ok(sessions);
    }


    @PostMapping("/sessions/filter")
    public ResponseEntity<PageResponse<ParkingSession>> filterSessions(@RequestBody SessionFilterRequest request) {
        log.info("Start Filter sessions: {}", request);
        PageResponse<ParkingSession> response = sessionService.getSessionsWithFilter(request);
        return ResponseEntity.ok(response);
    }

}
