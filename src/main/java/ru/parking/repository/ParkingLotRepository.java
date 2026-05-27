package ru.parking.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.parking.model.ParkingLot;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
@Slf4j
public class ParkingLotRepository {

    private final JdbcTemplate jdbcTemplate;

    public List<ParkingLot> findAll() {
        log.info("Start find all parking lots");
        String sql = """
                    SELECT id, name, rows_count as rowsCount, cols_count as colsCount, 
                           price_per_day as pricePerDay, created_at as createdAt,
                           is_current as isCurrent, is_deleted as isDeleted
                    FROM parking_lots 
                    WHERE is_deleted = false OR is_deleted IS NULL 
                    ORDER BY id
                """;
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(ParkingLot.class));
    }

    public ParkingLot findById(Long id) {
        String sql = "SELECT * FROM parking_lots WHERE id = ? AND (is_deleted = false OR is_deleted IS NULL)";
        List<ParkingLot> lots = jdbcTemplate.query(sql, new DataClassRowMapper<>(ParkingLot.class), id);
        return lots.isEmpty() ? null : lots.getFirst();
    }

    public ParkingLot save(ParkingLot lot) {
        String sql = "INSERT INTO parking_lots (name, rows_count, cols_count, price_per_day) VALUES (?, ?, ?, ?) RETURNING id";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, lot.getName());
            ps.setInt(2, lot.getRowsCount());
            ps.setInt(3, lot.getColsCount());
            ps.setDouble(4, lot.getPricePerDay());
            return ps;
        }, keyHolder);

        lot.setId(Objects.requireNonNull(keyHolder.getKey()).longValue());
        return lot;
    }

    public void update(ParkingLot lot) {
        String sql = "UPDATE parking_lots SET name = ?, rows_count = ?, cols_count = ?, price_per_day = ? WHERE id = ?";
        jdbcTemplate.update(sql, lot.getName(), lot.getRowsCount(), lot.getColsCount(), lot.getPricePerDay(), lot.getId());
    }

    public void softDelete(Long id) {
        String sql = "UPDATE parking_lots SET is_deleted = true WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    public void setCurrent(Long id) {
        // Сбросить все
        jdbcTemplate.update("UPDATE parking_lots SET is_current = false");
        // Установить текущую
        jdbcTemplate.update("UPDATE parking_lots SET is_current = true WHERE id = ?", id);
    }

    public ParkingLot findCurrent() {
        String sql = "SELECT * FROM parking_lots WHERE is_current = true AND (is_deleted = false OR is_deleted IS NULL)";
        List<ParkingLot> lots = jdbcTemplate.query(sql, new DataClassRowMapper<>(ParkingLot.class));
        return lots.isEmpty() ? null : lots.getFirst();
    }

}
