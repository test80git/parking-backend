package ru.parking.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.parking.model.Car;

import java.util.List;

@Repository
@RequiredArgsConstructor
@Slf4j
public class CarRepository {

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public List<Car> findAll() {
        String sql = "SELECT id, plate_number as plateNumber, brand, owner_id as ownerId FROM cars WHERE is_deleted = false OR is_deleted IS NULL";
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(Car.class));
    }

    public Car findById(Long id) {
        String sql = "SELECT id, plate_number as plateNumber, brand, owner_id as ownerId FROM cars WHERE id = ? AND (is_deleted = false OR is_deleted IS NULL)";
        List<Car> cars = jdbcTemplate.query(sql, new DataClassRowMapper<>(Car.class), id);
        return cars.isEmpty() ? null : cars.getFirst();
    }

    public Car findByPlateNumber(String plateNumber) {
        String sql = "SELECT id, plate_number as plateNumber, brand, owner_id as ownerId FROM cars WHERE plate_number = ?";
        List<Car> cars = jdbcTemplate.query(sql, new DataClassRowMapper<>(Car.class), plateNumber);
        return cars.isEmpty() ? null : cars.getFirst();
    }

    public void update(String plateNumber, String brand, Long ownerId) {
        String sql = "UPDATE cars SET brand = ?, owner_id = ? WHERE plate_number = ?";
        jdbcTemplate.update(sql, brand, ownerId, plateNumber);
    }

    public Car insert(String plateNumber, String brand, Long ownerId) {
        String sql = "INSERT INTO cars (plate_number, brand, owner_id) VALUES (?, ?, ?) RETURNING id";
        Long id = jdbcTemplate.queryForObject(sql, Long.class, plateNumber, brand, ownerId);
        Car car = new Car();
        car.setId(id);
        car.setPlateNumber(plateNumber);
        car.setBrand(brand);
        car.setOwnerId(ownerId);
        return car;
    }

    // Найти все машины владельца
    public List<Car> findByOwnerId(Long ownerId) {
        String sql = "SELECT id, plate_number as plateNumber, brand, owner_id as ownerId FROM cars WHERE owner_id = ? AND (is_deleted = false OR is_deleted IS NULL)";
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(Car.class), ownerId);
    }

    // Мягкое удаление машины
    public void softDelete(Long id) {
        String sql = "UPDATE cars SET is_deleted = true WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    // Обновление машины
    public void update(Car car) {
        String sql = "UPDATE cars SET plate_number = ?, brand = ?, owner_id = ? WHERE id = ?";
        jdbcTemplate.update(sql, car.getPlateNumber(), car.getBrand(), car.getOwnerId(), car.getId());
    }

    // Создание машины
    public Car insert(Car car) {
        String sql = "INSERT INTO cars (plate_number, brand, owner_id) VALUES (?, ?, ?) RETURNING id";
        Long id = jdbcTemplate.queryForObject(sql, Long.class, car.getPlateNumber(), car.getBrand(), car.getOwnerId());
        car.setId(id);
        return car;
    }

    public List<Car> findByOwnerIds(List<Long> ownerIds) {
        String sql = "SELECT id, plate_number as plateNumber, brand, owner_id as ownerId FROM cars " +
                     "WHERE owner_id IN (:ownerIds) AND (is_deleted = false OR is_deleted IS NULL)";

        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("ownerIds", ownerIds);

        log.info("Запрос в БД: {}", sql);
        return namedParameterJdbcTemplate.query(sql, params, new DataClassRowMapper<>(Car.class));
    }

}
