package ru.parking.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.parking.model.ParkingSession;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
@Slf4j
public class SessionRepository {

    private final JdbcTemplate jdbcTemplate;

    // Найти сессию по ID
    public ParkingSession findById(Long sessionId) {
        String sql = """
                    SELECT ps.*,
                           s.spot_number as spotNumber,
                           c.plate_number as carNumber,
                           o.full_name as ownerName
                    FROM parking_sessions ps
                    JOIN spots s ON ps.spot_id = s.id
                    JOIN cars c ON ps.car_id = c.id
                    JOIN owners o ON c.owner_id = o.id
                    WHERE ps.id = ? AND ps.is_deleted = false
                """;

        List<ParkingSession> sessions = jdbcTemplate.query(sql, new DataClassRowMapper<>(ParkingSession.class), sessionId);
        return sessions.isEmpty() ? null : sessions.getFirst();
    }

    // Получить все активные сессии для стоянки (с данными о месте, машине, владельце)
    public List<ParkingSession> findActiveByLotId(Long lotId) {
        String sql = """
                    SELECT ps.*,
                           s.spot_number as spotNumber,
                           c.plate_number as carNumber,
                           c.brand as carBrand,
                           o.phone as phone,
                           o.full_name as ownerName
                    FROM parking_sessions ps
                    JOIN spots s ON ps.spot_id = s.id
                    JOIN cars c ON ps.car_id = c.id
                    JOIN owners o ON c.owner_id = o.id
                    WHERE s.lot_id = ?
                      AND ps.is_deleted = false
                      AND ps.end_time >= NOW()
                    ORDER BY ps.start_time
                """;
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(ParkingSession.class), lotId);
    }

    public List<ParkingSession> findAllBySpotId(Long spotId) {
        String sql = """
                    SELECT ps.*,
                           s.spot_number as spotNumber,
                           c.plate_number as carNumber,
                            c.brand as carBrand,
                            o.phone as phone,
                           o.full_name as ownerName
                    FROM parking_sessions ps
                    JOIN spots s ON ps.spot_id = s.id
                    JOIN cars c ON ps.car_id = c.id
                    JOIN owners o ON c.owner_id = o.id
                    WHERE ps.spot_id = ? 
                        AND ps.is_deleted = false 
                        AND ps.end_time > NOW()
                    ORDER BY ps.start_time DESC 
                """;
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(ParkingSession.class), spotId);
    }

    /**
     * Сохранить сессию
     */
    public ParkingSession save(ParkingSession session) {
        log.info("Saving session: {}", session);

        String sql = """
                    INSERT INTO parking_sessions (spot_id, car_id, start_time, end_time, total_price, status, is_paid)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    RETURNING id
                """;

        Long sessionId = jdbcTemplate.queryForObject(sql, Long.class,
                session.getSpotId(),
                session.getCarId(),
                session.getStartTime(),
                session.getEndTime(),
                session.getTotalPrice() != null ? session.getTotalPrice() : 0.0,
                session.getStatus(),
                session.getIsPaid() != null ? session.getIsPaid() : false
        );

        session.setId(sessionId);
        return session;
    }

    /** Оплатить сессию
     */
    public void markAsPaid(Long sessionId) {
        String sql = "UPDATE parking_sessions SET is_paid = true, updated_at = NOW() WHERE id = ?";
        jdbcTemplate.update(sql, sessionId);
    }

    /**
     * Освободить место (мягкое удаление)
     */
    public Long delete(Long sessionId) {
        // Сначала получить spot_id
        String getSpotSql = "SELECT spot_id FROM parking_sessions WHERE id = ?";
        Long spotId = jdbcTemplate.queryForObject(getSpotSql, Long.class, sessionId);
        log.info("Найдена сессия с spotId: {}", spotId);
        // Мягкое удаление сессии
        String sql = "UPDATE parking_sessions SET is_deleted = true, updated_at = NOW() WHERE id = ?";
        jdbcTemplate.update(sql, sessionId);

        return spotId;
    }

    /**
     * Обновляет идентификатор автомобиля в сессии парковки.
     * Используется при изменении машины, связанной с бронью/занятостью.
     *
     * @param carId   новый идентификатор автомобиля
     * @param session объект сессии, содержащий ID сессии для обновления
     */
    public void updateCarId(Long carId, ParkingSession session) {
        String sql = "UPDATE parking_sessions SET car_id = ?, updated_at = NOW() WHERE id = ?";
        jdbcTemplate.update(sql, carId, session.getId());
    }

    /**
     * Обновляет основные поля сессии парковки: время окончания, стоимость, статус оплаты и статус брони.
     * Вызывается при редактировании существующей брони/занятости.
     *
     * @param session объект сессии с новыми значениями полей (endTime, totalPrice, isPaid, status, id)
     */
    public void updateSessionFields(ParkingSession session) {
        String sql = """
                    UPDATE parking_sessions
                    SET end_time = ?,
                        total_price = ?,
                        is_paid = ?,
                        status = ?,
                        updated_at = NOW()
                    WHERE id = ?
                """;
        jdbcTemplate.update(sql,
                session.getEndTime(),
                session.getTotalPrice(),
                session.getIsPaid(),
                session.getStatus(),
                session.getId()
        );
        log.info("Updated session fields for id: {}", session.getId());
    }


    // Получить все сессии (история) с фильтрацией
    public List<ParkingSession> findAllSessions(Long spotId, String carNumber, String ownerName, Boolean isPaid,
                                                LocalDateTime startDateFrom, LocalDateTime startDateTo,
                                                String sortField, String sortOrder,
                                                int limit, int offset) {
        StringBuilder sql = new StringBuilder("""
        SELECT ps.*, 
               s.spot_number as spotNumber,
               c.plate_number as carNumber,
               c.brand as carBrand,
               o.phone as phone,
               o.full_name as ownerName
        FROM parking_sessions ps
        JOIN spots s ON ps.spot_id = s.id
        JOIN cars c ON ps.car_id = c.id
        JOIN owners o ON c.owner_id = o.id
        WHERE ps.is_deleted = false
    """);

        List<Object> params = new ArrayList<>();

        if (spotId != null) {
            sql.append(" AND ps.spot_id = ?");
            params.add(spotId);
        }
        if (carNumber != null && !carNumber.isEmpty()) {
            sql.append(" AND c.plate_number ILIKE ?");
            params.add("%" + carNumber + "%");
        }
        if (ownerName != null && !ownerName.isEmpty()) {
            sql.append(" AND o.full_name ILIKE ?");
            params.add("%" + ownerName + "%");
        }
        if (isPaid != null) {
            sql.append(" AND ps.is_paid = ?");
            params.add(isPaid);
        }
        if (startDateFrom != null) {
            sql.append(" AND ps.start_time >= ?");
            params.add(startDateFrom);
        }
        if (startDateTo != null) {
            sql.append(" AND ps.start_time <= ?");
            params.add(startDateTo);
        }

        String order = "asc".equalsIgnoreCase(sortOrder) ? "ASC" : "DESC";

        // Маппинг полей для сортировки
        String orderByField;
        switch (sortField) {
            case "spotNumber":
                orderByField = "s.spot_number";
                break;
            case "carNumber":
                orderByField = "c.plate_number";
                break;
            case "carBrand":
                orderByField = "c.brand";
                break;
            case "ownerName":
                orderByField = "o.full_name";
                break;
            case "totalPrice":
                orderByField = "ps.total_price";
                break;
            case "isPaid":
                orderByField = "ps.is_paid";
                break;
            case "startTime":
                orderByField = "ps.start_time";
                break;
            case "endTime":
                orderByField = "ps.end_time";
                break;
            default:
                orderByField = "ps.id";
                break;
        }

        sql.append(" ORDER BY ").append(orderByField).append(" ").append(order);

        sql.append(" LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        return jdbcTemplate.query(sql.toString(), new DataClassRowMapper<>(ParkingSession.class), params.toArray());
    }

    // Подсчёт общего количества для пагинации
    public int countAllSessions(Long spotId, String carNumber, String ownerName, Boolean isPaid,
                                LocalDateTime startDateFrom, LocalDateTime startDateTo) {
        StringBuilder sql = new StringBuilder("""
        SELECT COUNT(*)
        FROM parking_sessions ps
        JOIN spots s ON ps.spot_id = s.id
        JOIN cars c ON ps.car_id = c.id
        JOIN owners o ON c.owner_id = o.id
        WHERE ps.is_deleted = false
    """);

        List<Object> params = new ArrayList<>();

        if (spotId != null) {
            sql.append(" AND ps.spot_id = ?");
            params.add(spotId);
        }
        if (carNumber != null && !carNumber.isEmpty()) {
            sql.append(" AND c.plate_number ILIKE ?");
            params.add("%" + carNumber + "%");
        }
        if (ownerName != null && !ownerName.isEmpty()) {
            sql.append(" AND o.full_name ILIKE ?");
            params.add("%" + ownerName + "%");
        }
        if (isPaid != null) {
            sql.append(" AND ps.is_paid = ?");
            params.add(isPaid);
        }
        if (startDateFrom != null) {
            sql.append(" AND ps.start_time >= ?");
            params.add(startDateFrom);
        }
        if (startDateTo != null) {
            sql.append(" AND ps.start_time <= ?");
            params.add(startDateTo);
        }

        Integer i = jdbcTemplate.queryForObject(sql.toString(), Integer.class, params.toArray());
        assert i != null;
        return i;
    }

}