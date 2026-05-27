package ru.parking.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.parking.model.ParkingLot;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(ParkingLotRepository.class)
class ParkingLotRepositoryTest {

    @SuppressWarnings("resource")
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private ParkingLotRepository parkingLotRepository;

    @BeforeEach
    void setUp() {
        parkingLotRepository = new ParkingLotRepository(jdbcTemplate);

        // Создание таблицы
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS parking_lots (" +
                             "id SERIAL PRIMARY KEY, name VARCHAR(100) NOT NULL, " +
                             "rows_count INT DEFAULT 4, cols_count INT DEFAULT 5, " +
                             "price_per_day DECIMAL(10,2) DEFAULT 100.00, " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "is_current BOOLEAN DEFAULT FALSE, " +
                             "is_deleted BOOLEAN DEFAULT FALSE)");

        // Очистка таблицы
        jdbcTemplate.execute("TRUNCATE TABLE parking_lots RESTART IDENTITY CASCADE");
    }

    // ========== FIND ALL TESTS ==========

    @Test
    void findAll_ShouldReturnAllNotDeletedLots() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name, rows_count, cols_count) VALUES (1, 'Северная', 4, 5)");
        jdbcTemplate.update("INSERT INTO parking_lots (id, name, rows_count, cols_count) VALUES (2, 'Южная', 3, 8)");

        // When
        List<ParkingLot> lots = parkingLotRepository.findAll();

        // Then
        assertThat(lots).hasSize(2);
        assertThat(lots).extracting(ParkingLot::getName).containsExactly("Северная", "Южная");
    }

    @Test
    void findAll_ShouldIgnoreDeletedLots() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name) VALUES (1, 'Активная')");
        jdbcTemplate.update("INSERT INTO parking_lots (id, name, is_deleted) VALUES (2, 'Удаленная', true)");

        // When
        List<ParkingLot> lots = parkingLotRepository.findAll();

        // Then
        assertThat(lots).hasSize(1);
        assertThat(lots.getFirst().getName()).isEqualTo("Активная");
    }

    // ========== FIND BY ID TESTS ==========

    @Test
    void findById_WhenExists_ShouldReturnLot() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name, rows_count, cols_count) VALUES (1, 'Северная', 4, 5)");

        // When
        ParkingLot lot = parkingLotRepository.findById(1L);

        // Then
        assertThat(lot).isNotNull();
        assertThat(lot.getName()).isEqualTo("Северная");
        assertThat(lot.getRowsCount()).isEqualTo(4);
        assertThat(lot.getColsCount()).isEqualTo(5);
    }

    @Test
    void findById_WhenNotExists_ShouldReturnNull() {
        // When
        ParkingLot lot = parkingLotRepository.findById(999L);

        // Then
        assertThat(lot).isNull();
    }

    @Test
    void findById_WhenDeleted_ShouldReturnNull() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name, is_deleted) VALUES (1, 'Удаленная', true)");

        // When
        ParkingLot lot = parkingLotRepository.findById(1L);

        // Then
        assertThat(lot).isNull();
    }

    // ========== SAVE (INSERT) TESTS ==========

    @Test
    void save_ShouldInsertNewLot() {
        // Given
        ParkingLot lot = new ParkingLot();
        lot.setName("Западная");
        lot.setRowsCount(5);
        lot.setColsCount(6);
        lot.setPricePerDay(150.0);

        // When
        ParkingLot saved = parkingLotRepository.save(lot);

        // Then
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Западная");
        assertThat(saved.getRowsCount()).isEqualTo(5);
        assertThat(saved.getColsCount()).isEqualTo(6);
        assertThat(saved.getPricePerDay()).isEqualTo(150.0);
    }

    // ========== UPDATE TESTS ==========

    @Test
    void update_ShouldModifyExistingLot() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name, rows_count, cols_count, price_per_day) " +
                            "VALUES (1, 'Старое Название', 4, 5, 100)");

        ParkingLot lot = new ParkingLot();
        lot.setId(1L);
        lot.setName("Новое Название");
        lot.setRowsCount(6);
        lot.setColsCount(7);
        lot.setPricePerDay(200.0);

        // When
        parkingLotRepository.update(lot);

        // Then
        ParkingLot updated = parkingLotRepository.findById(1L);
        assertThat(updated.getName()).isEqualTo("Новое Название");
        assertThat(updated.getRowsCount()).isEqualTo(6);
        assertThat(updated.getColsCount()).isEqualTo(7);
        assertThat(updated.getPricePerDay()).isEqualTo(200.0);
    }

    // ========== SOFT DELETE TESTS ==========

    @Test
    void softDelete_ShouldMarkLotAsDeleted() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name) VALUES (1, 'Для Удаления')");

        // When
        parkingLotRepository.softDelete(1L);

        // Then
        ParkingLot deleted = parkingLotRepository.findById(1L);
        assertThat(deleted).isNull();
    }

    @Test
    void softDelete_ShouldNotRemoveFromFindAll() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name) VALUES (1, 'Активная')");
        jdbcTemplate.update("INSERT INTO parking_lots (id, name) VALUES (2, 'Для Удаления')");

        // When
        parkingLotRepository.softDelete(2L);

        // Then
        List<ParkingLot> lots = parkingLotRepository.findAll();
        assertThat(lots).hasSize(1);
        assertThat(lots.getFirst().getName()).isEqualTo("Активная");
    }

    // ========== SET CURRENT TESTS ==========

    @Test
    void setCurrent_ShouldSetOneLotAsCurrent() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name) VALUES (1, 'Первая')");
        jdbcTemplate.update("INSERT INTO parking_lots (id, name) VALUES (2, 'Вторая')");

        // When
        parkingLotRepository.setCurrent(2L);

        // Then
        ParkingLot current = parkingLotRepository.findCurrent();
        assertThat(current).isNotNull();
        assertThat(current.getId()).isEqualTo(2L);
        assertThat(current.getName()).isEqualTo("Вторая");
    }

    @Test
    void setCurrent_ShouldUnsetPreviousCurrent() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name, is_current) VALUES (1, 'Старая', true)");
        jdbcTemplate.update("INSERT INTO parking_lots (id, name) VALUES (2, 'Новая')");

        // When
        parkingLotRepository.setCurrent(2L);

        // Then
        ParkingLot oldCurrent = parkingLotRepository.findById(1L);
        assertThat(oldCurrent.getIsCurrent()).isFalse();

        ParkingLot newCurrent = parkingLotRepository.findCurrent();
        assertThat(newCurrent.getId()).isEqualTo(2L);
    }

    // ========== FIND CURRENT TESTS ==========

    @Test
    void findCurrent_WhenExists_ShouldReturnCurrentLot() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name, is_current) VALUES (1, 'Текущая', true)");
        jdbcTemplate.update("INSERT INTO parking_lots (id, name, is_current) VALUES (2, 'Обычная', false)");

        // When
        ParkingLot current = parkingLotRepository.findCurrent();

        // Then
        assertThat(current).isNotNull();
        assertThat(current.getId()).isEqualTo(1L);
        assertThat(current.getName()).isEqualTo("Текущая");
    }

    @Test
    void findCurrent_WhenNotExists_ShouldReturnNull() {
        // When
        ParkingLot current = parkingLotRepository.findCurrent();

        // Then
        assertThat(current).isNull();
    }

    @Test
    void findCurrent_WhenCurrentIsDeleted_ShouldReturnNull() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_lots (id, name, is_current, is_deleted) VALUES (1, 'Удаленная', true, true)");

        // When
        ParkingLot current = parkingLotRepository.findCurrent();

        // Then
        assertThat(current).isNull();
    }
}