package ru.parking.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.parking.model.Spot;
import java.util.List;

@Repository
@RequiredArgsConstructor
@Slf4j
public class SpotRepository {

    private final JdbcTemplate jdbcTemplate;

    public List<Spot> findByLotId(Long lotId) {
        log.info("Start Find Spot by LotId: {}", lotId);
        String sql = "SELECT id, lot_id as lotId, spot_number as spotNumber, status FROM spots WHERE lot_id = ?";
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(Spot.class), lotId);
    }

    /**
     * Обновить статус места
     */
    public void updateSpotStatus(Long spotId, String status) {
        String sql = "UPDATE spots SET status = ? WHERE id = ?";
        jdbcTemplate.update(sql, status, spotId);
    }



}