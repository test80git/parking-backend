package ru.parking.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.parking.model.ParkingSession;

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

//    public ParkingSession save(ParkingSession session) {
//        log.info("Saving session: {}", session);
//
//        // 1. Создать или найти владельца
//        String ownerSql = """
//                    INSERT INTO owners (full_name, phone)
//                    VALUES (?, ?)
//                    ON CONFLICT (phone) DO UPDATE SET full_name = EXCLUDED.full_name
//                    RETURNING id
//                """;
//
//        Long ownerId = jdbcTemplate.queryForObject(ownerSql, Long.class,
//                session.getOwnerName() != null ? session.getOwnerName() : "",
//                session.getPhone() != null ? session.getPhone() : ""
//        );
//
//        // 2. Создать или найти машину
//        String carSql = """
//                    INSERT INTO cars (plate_number, brand, owner_id)
//                    VALUES (?, ?, ?)
//                    ON CONFLICT (plate_number) DO UPDATE SET brand = EXCLUDED.brand
//                    RETURNING id
//                """;
//
//        Long carId = jdbcTemplate.queryForObject(carSql, Long.class,
//                session.getCarNumber(),
//                session.getCarBrand() != null ? session.getCarBrand() : "",
//                ownerId
//        );
//
//        // 3. Создать сессию парковки
//        String sessionSql = """
//                    INSERT INTO parking_sessions (spot_id, car_id, start_time, end_time, total_price, status, is_paid)
//                    VALUES (?, ?, ?, ?, ?, ?, ?)
//                    RETURNING id
//                """;
//
//        Long sessionId = jdbcTemplate.queryForObject(sessionSql, Long.class,
//                session.getSpotId(),
//                carId,
//                session.getStartTime(),
//                session.getEndTime(),
//                session.getTotalPrice() != null ? session.getTotalPrice() : 0.0,
//                session.getStatus(),
//                session.getIsPaid() != null ? session.getIsPaid() : false
//        );
//        // Обновить статус места
//        String updateSpotSql = "UPDATE spots SET status = ? WHERE id = ?";
//        int updated = jdbcTemplate.update(updateSpotSql, session.getStatus(), session.getSpotId());
//        log.info("Обновлено мест: {}, новый статус: {}", updated, session.getStatus());
//
//        session.setId(sessionId);
//        session.setCarId(carId);
//        return session;
//    }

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

    // Оплатить сессию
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

    // Обновить сессию
    public void update(Long carId, ParkingSession session) {
        String sql = "UPDATE parking_sessions SET car_id = ?, updated_at = NOW() WHERE id = ?";
        jdbcTemplate.update(sql, carId, session.getId());
    }


    public void updateFields(ParkingSession session) {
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

}