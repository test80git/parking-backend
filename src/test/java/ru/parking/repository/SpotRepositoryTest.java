package ru.parking.repository;

import lombok.extern.slf4j.Slf4j;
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
import ru.parking.model.Spot;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(SpotRepository.class)
@Slf4j
class SpotRepositoryTest {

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

    private SpotRepository spotRepository;
    private Long testLotId;

    @BeforeEach
    void setUp() {
        spotRepository = new SpotRepository(jdbcTemplate);

        // Создание таблиц
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS spots (" +
                             "id SERIAL PRIMARY KEY, lot_id INT, spot_number VARCHAR(10), " +
                             "status VARCHAR(20) DEFAULT 'free', " +
                             "is_deleted BOOLEAN DEFAULT FALSE)");

        // Очистка
        jdbcTemplate.execute("TRUNCATE TABLE spots RESTART IDENTITY CASCADE");

        // Создание тестовой стоянки
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS parking_lots (" +
                             "id SERIAL PRIMARY KEY, name VARCHAR(100))");
        jdbcTemplate.update("INSERT INTO parking_lots (id, name) VALUES (1, 'Тестовая стоянка')");
        testLotId = 1L;
    }

    // ========== FIND BY LOT ID TESTS ==========

    @Test
    void findByLotId_ShouldReturnAllSpotsForLot() {
        // Given
        jdbcTemplate.update("INSERT INTO spots (lot_id, spot_number, status) VALUES (1, 'A1', 'free')");
        jdbcTemplate.update("INSERT INTO spots (lot_id, spot_number, status) VALUES (1, 'A2', 'occupied')");
        jdbcTemplate.update("INSERT INTO spots (lot_id, spot_number, status) VALUES (1, 'A3', 'booked')");

        // When
        List<Spot> spots = spotRepository.findByLotId(testLotId);

        // Then
        assertThat(spots).hasSize(3);
        assertThat(spots).extracting(Spot::getSpotNumber).containsExactly("A1", "A2", "A3");
    }

    @Test
    void findByLotId_WhenNoSpots_ShouldReturnEmptyList() {
        // When
        List<Spot> spots = spotRepository.findByLotId(999L);

        // Then
        assertThat(spots).isEmpty();
    }

    // ========== UPDATE SPOT STATUS TESTS ==========

    @Test
    void updateSpotStatus_ShouldChangeStatus() {
        // Given
        jdbcTemplate.update("INSERT INTO spots (id, lot_id, spot_number, status) VALUES (1, 1, 'A1', 'free')");

        // When
        spotRepository.updateSpotStatus(1L, "occupied");

        // Then
        Spot spot = spotRepository.findByLotId(1L).getFirst();
        assertThat(spot.getStatus()).isEqualTo("occupied");
    }

    // ========== SOFT DELETE BY LOT ID TESTS ==========

    @Test
    void softDeleteByLotId_ShouldMarkAllSpotsAsDeleted() {
        // Given
        jdbcTemplate.update("INSERT INTO spots (id, lot_id, spot_number) VALUES (1, 1, 'A1')");
        jdbcTemplate.update("INSERT INTO spots (id, lot_id, spot_number) VALUES (2, 1, 'A2')");

        // When
        spotRepository.softDeleteByLotId(1L);

        // Then
        List<Spot> spots = spotRepository.findByLotId(1L);
        log.info("Список Spots: {}", spots);
        assertThat(spots.getFirst().getIsDeleted()).isEqualTo(true);
    }

    // ========== GENERATE SPOTS TESTS ==========

    @Test
    void generateSpots_ShouldCreateCorrectNumberOfSpots() {
        // Given
        int rows = 3;
        int cols = 4;

        // When
        spotRepository.generateSpots(testLotId, rows, cols);

        // Then
        List<Spot> spots = spotRepository.findByLotId(testLotId);
        assertThat(spots).hasSize(rows * cols); // 12 мест
    }

    @Test
    void generateSpots_ShouldCreateSpotsWithCorrectNames() {
        // Given
        int rows = 2;
        int cols = 3;

        // When
        spotRepository.generateSpots(testLotId, rows, cols);

        // Then
        List<Spot> spots = spotRepository.findByLotId(testLotId);
        List<String> spotNumbers = spots.stream()
                .map(Spot::getSpotNumber)
                .toList();

        assertThat(spotNumbers).containsExactly("A1", "A2", "A3", "B1", "B2", "B3");
    }

    @Test
    void generateSpots_ShouldCreateSpotsWithFreeStatus() {
        // Given
        int rows = 2;
        int cols = 2;

        // When
        spotRepository.generateSpots(testLotId, rows, cols);

        // Then
        List<Spot> spots = spotRepository.findByLotId(testLotId);
        assertThat(spots).allMatch(spot -> spot.getStatus().equals("free"));
    }

}
