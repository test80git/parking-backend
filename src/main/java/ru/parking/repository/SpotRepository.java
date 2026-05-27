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
        String sql = "SELECT id, lot_id as lotId, spot_number as spotNumber, status, is_deleted as isDeleted FROM spots WHERE lot_id = ?";
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(Spot.class), lotId);
    }

    /**
     * Обновить статус места
     */
    public void updateSpotStatus(Long spotId, String status) {
        String sql = "UPDATE spots SET status = ? WHERE id = ?";
        jdbcTemplate.update(sql, status, spotId);
    }

    public void softDeleteByLotId(Long lotId) {
        String sql = "UPDATE spots SET is_deleted = true WHERE lot_id = ?";
       int i = jdbcTemplate.update(sql, lotId);
       log.info("Delete Spot by LotId: {}: {}", lotId, i>0?"YES":"NO");
    }

    /**
     * Заполнение таблицы именами места
     *
     * @param lotId - номер автостоянки
     * @param rows - количество рядов
     * @param cols - количество мест в ряду
     */
    public void generateSpots(Long lotId, int rows, int cols) {
        String sql = "INSERT INTO spots (lot_id, spot_number, status) VALUES (?, ?, 'free')";

        for (int i = 0; i < rows; i++) {
            char rowChar = (char) ('A' + i);
            for (int j = 1; j <= cols; j++) {
                String spotNumber = String.valueOf(rowChar) + j;
                jdbcTemplate.update(sql, lotId, spotNumber);
            }
        }
    }

}
