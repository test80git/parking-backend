package ru.parking.controller;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.parking.dto.PageResponse;
import ru.parking.dto.SessionFilterRequest;
import ru.parking.model.ParkingSession;
import ru.parking.service.SessionService;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportsController {

    private static final Logger log = LoggerFactory.getLogger(ReportsController.class);
    private final SessionService sessionService;

    @PostMapping("/sessions")
    public ResponseEntity<PageResponse<ParkingSession>> filterSessions(@RequestBody SessionFilterRequest request) {
        log.info("Filter sessions: {}", request);
        PageResponse<ParkingSession> response = sessionService.getSessionsWithFilter(request);
        return ResponseEntity.ok(response);
    }

}
