package ru.parking.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.parking.dto.CreateSessionRequest;
import ru.parking.dto.PageResponse;
import ru.parking.dto.SessionFilterRequest;
import ru.parking.model.Car;
import ru.parking.model.Owner;
import ru.parking.model.ParkingSession;
import ru.parking.repository.SessionRepository;
import ru.parking.service.CarService;
import ru.parking.service.OwnerService;
import ru.parking.service.SessionService;
import ru.parking.service.SpotService;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class SessionServiceImpl implements SessionService {

    private final CarService carService;
    private final OwnerService ownerService;
    private final SpotService spotService;
    private final SessionRepository sessionRepository;

    @Override
    public ParkingSession findById(Long sessionId) {
        log.info("Start Finding session By Id: {}", sessionId);
        return sessionRepository.findById(sessionId);
    }

    @Override
    public List<ParkingSession> findActiveByLotId(Long lotId) {
        log.info("Start Finding Active sessions by lotId {}", lotId);
        return sessionRepository.findActiveByLotId(lotId);
    }

    @Override
    public List<ParkingSession> findAllBySpotId(Long spotId) {
        log.info("Start Finding all sessions by spotId {}", spotId);
        List<ParkingSession> sessions = sessionRepository.findAllBySpotId(spotId);
        log.info("Получили все активные сессии в кол-ве: {}", sessions.size());
        return sessions;
    }

    @Override
    public ParkingSession findActiveBySpotId(Long spotId) {
        log.info("Start Finding active session by spotId {}", spotId);
        ParkingSession sessions = findAllBySpotId(spotId).getFirst();
        log.info("Получили одну активную сессию: {}", sessions);
        return sessions;
    }

    @Override
    @Transactional(rollbackFor = Exception.class,
            timeout = 30,
            isolation = Isolation.READ_COMMITTED)
    public void updateCarAndOwner(ParkingSession session) {
        log.info("Start method updateCarAndOwner with ParkingSession {}", session);
        Owner owner = findOrCreateOwner(session);
        Car car = findOrCreateCar(session, owner);
        sessionRepository.updateCarId(car.getId(), session);
    }

    @Override
    @Transactional(rollbackFor = Exception.class,
            timeout = 10,
            isolation = Isolation.READ_COMMITTED)
    public ParkingSession createSession(CreateSessionRequest request) {
        log.info("Start Creating session by request: {}", request);

        if (hasOverlap(request.getSpotId(), request.getStartTime(), request.getEndTime(), null)) {
            throw new IllegalArgumentException("Даты пересекаются");
        }

        ParkingSession session = getParkingSession(request);
        Owner owner = findOrCreateOwner(session);
        Car car = findOrCreateCar(session, owner);
        session.setCarId(car.getId());
        ParkingSession saved = sessionRepository.save(session);
        spotService.updateSpotStatus(session.getSpotId(), session.getStatus());

        return saved;
    }

    private static ParkingSession getParkingSession(CreateSessionRequest request) {
        ParkingSession session = new ParkingSession();
        session.setSpotId(request.getSpotId());
        session.setStatus(request.getStatus());
        session.setCarNumber(request.getCarNumber());
        session.setCarBrand(request.getCarBrand());
        session.setOwnerName(request.getOwnerName());
        session.setPhone(request.getPhone());
        session.setStartTime(request.getStartTime());
        session.setEndTime(request.getEndTime());
        session.setTotalPrice(request.getTotalPrice() != null ? request.getTotalPrice() : 0.0);
        session.setIsPaid(request.getIsPaid() != null ? request.getIsPaid() : false);
        return session;
    }

    @Override
    @Transactional(rollbackFor = Exception.class,
            timeout = 10)
    public void deleteSession(Long sessionId) {
        log.info("Start Deleting session: {}", sessionId);
        Long spotId = sessionRepository.delete(sessionId);
        // Обновить статус места на 'free'
        spotService.updateSpotStatus(spotId, "free");
    }

    @Override
    @Transactional
    public void paySession(Long sessionId) {
        log.info("Start Paying session: {}", sessionId);
        sessionRepository.markAsPaid(sessionId);
    }

    @Override
    @Transactional
    public ParkingSession updateSession(Long sessionId, CreateSessionRequest request) {
        log.info("Updating session {}: {}", sessionId, request);

        // Проверка пересечения дат
        if (hasOverlap(request.getSpotId(), request.getStartTime(), request.getEndTime(), sessionId)) {
            throw new IllegalArgumentException("Данные даты пересекаются с существующей бронью или занятостью");
        }

        // Получаем существующую сессию
        ParkingSession existingSession = findById(sessionId);
        updateSessionFromRequest(request, existingSession);

        // Обновляем связанные данные
        updateCarAndOwner(existingSession);
        updateSessionFields(existingSession);
        updateSpotStatus(existingSession.getSpotId(), existingSession.getStatus());

        return existingSession;
    }

    @Override
    @Transactional
    public void updateSpotStatus(Long spotId, String status) {
        log.info("Start Updating spot status : {} where id: {}", status, spotId);
        spotService.updateSpotStatus(spotId, status);
    }

    @Override
    @Transactional
    public void updateSessionFields(ParkingSession session) {
        log.info("Start Updating session fields: {}", session);
        sessionRepository.updateSessionFields(session);
    }

    @Override
    public boolean hasOverlap(Long spotId, LocalDateTime startTime, LocalDateTime endTime, Long excludeSessionId) {
        log.info("Проверка перекрытия для точки {} от {} до {}", spotId, startTime, endTime);

        List<ParkingSession> sessions = sessionRepository.findAllBySpotId(spotId);

        for (ParkingSession session : sessions) {
            // Исключаем текущую сессию при редактировании
            if (session.getId().equals(excludeSessionId)) {
                continue;
            }

            LocalDateTime existingStart = session.getStartTime();
            LocalDateTime existingEnd = session.getEndTime();

            // Проверка на пересечение даты
            boolean overlaps = (startTime.isBefore(existingEnd) && endTime.isAfter(existingStart));

            if (overlaps) {
                log.warn("Обнаружено перекрытие с сессией {}: {} - {}", session.getId(), existingStart, existingEnd);
                return true;
            }
        }
        return false;
    }

    @Override
    public PageResponse<ParkingSession> getSessionsWithFilter(SessionFilterRequest filter) {
        int offset = (filter.getPage() - 1) * filter.getSize();
        List<ParkingSession> sessions = sessionRepository.findAllSessions(
                filter.getSpotId(), filter.getCarNumber(), filter.getOwnerName(),
                filter.getIsPaid(), filter.getStartDateFrom(), filter.getStartDateTo(),
                filter.getSortField(), filter.getSortOrder(),
                filter.getSize(), offset
        );
        int total = sessionRepository.countAllSessions(
                filter.getSpotId(), filter.getCarNumber(), filter.getOwnerName(),
                filter.getIsPaid(), filter.getStartDateFrom(), filter.getStartDateTo()
        );

        PageResponse<ParkingSession> response = new PageResponse<>();
        response.setContent(sessions);
        response.setTotal(total);
        response.setPage(filter.getPage());
        response.setSize(filter.getSize());
        return response;
    }


    private Owner findOrCreateOwner(ParkingSession session) {
        Owner owner = ownerService.findOrCreate(
                session.getOwnerName() != null ? session.getOwnerName() : "",
                session.getPhone() != null ? session.getPhone() : ""
        );
        log.info("Owner is {}", owner);
        return owner;
    }

    private Car findOrCreateCar(ParkingSession session, Owner owner) {
        Car car = carService.saveOrUpdate(
                session.getCarNumber(),
                session.getCarBrand() != null ? session.getCarBrand() : "",
                owner.getId()
        );
        log.info("Car is {}", car);
        return car;
    }

    private void updateSessionFromRequest(CreateSessionRequest request, ParkingSession existingSession) {
        if (existingSession == null) {
            throw new IllegalArgumentException("Сессия не найдена");
        }
        if (!existingSession.getSpotId().equals(request.getSpotId())) {
            throw new IllegalArgumentException("Нельзя изменить место сессии");
        }
        // Обновляем поля
        existingSession.setEndTime(request.getEndTime());
        existingSession.setTotalPrice(request.getTotalPrice());
        existingSession.setIsPaid(request.getIsPaid());
        existingSession.setStatus(request.getStatus());
        existingSession.setCarNumber(request.getCarNumber());
        existingSession.setCarBrand(request.getCarBrand());
        existingSession.setOwnerName(request.getOwnerName());
        existingSession.setPhone(request.getPhone());
    }

}
