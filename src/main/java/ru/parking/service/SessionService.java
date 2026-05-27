package ru.parking.service;

import ru.parking.dto.CreateSessionRequest;
import ru.parking.dto.PageResponse;
import ru.parking.dto.SessionFilterRequest;
import ru.parking.model.ParkingSession;

import java.time.LocalDateTime;
import java.util.List;

public interface SessionService {

    /**
     * Найти сессию по ID
     */
    ParkingSession findById(Long sessionId);

    /**
     * Получить все активные сессии для стоянки (с данными о месте, машине, владельце)
     */
    List<ParkingSession> findActiveByLotId(Long lotId);

    /**
     * Получить сессию по ID места (активная, если есть)
     */
    ParkingSession findActiveBySpotId(Long spotId);

    /**
     * Получить все сессии для места (история)
     */
    List<ParkingSession> findAllBySpotId(Long spotId);

    /**
     * Обновляем машину и владельца
     * @param parkingSession
     */
    void updateCarAndOwner(ParkingSession parkingSession);

    /**
     * Создать сессию
     * @param request
     * @return
     */
    ParkingSession createSession(CreateSessionRequest request);

    /**
     * Удалить сессию
     * @param sessionId
     */
    void deleteSession(Long sessionId);

    /**
     * Оплатить сессию
     * @param sessionId
     */
    void paySession(Long sessionId);

    ParkingSession updateSession(Long sessionId, CreateSessionRequest request);

    /**
     * Обновляем статус места
     * @param spotId
     * @param status
     */
    void updateSpotStatus(Long spotId, String status);

    /**
     * Обновляем поля сессии (end_time, total_price, is_paid, status)
     * @param session
     */
    void updateSessionFields(ParkingSession session);

    /**
     * Проверка на пересечение даты
     */
    boolean hasOverlap(Long spotId, LocalDateTime startTime, LocalDateTime endTime, Long excludeSessionId);

    PageResponse<ParkingSession> getSessionsWithFilter(SessionFilterRequest filter);

}
