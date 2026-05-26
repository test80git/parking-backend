package ru.parking.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.parking.model.ParkingLot;

import java.util.List;

@Repository
@RequiredArgsConstructor
@Slf4j
public class ParkingLotRepository {

    private final JdbcTemplate jdbcTemplate;

    public List<ParkingLot> findAll() {
        log.info("Start find all parking lots");
        String sql = "SELECT * FROM parking_lots WHERE is_deleted = false OR is_deleted IS NULL";
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(ParkingLot.class));
    }
}
