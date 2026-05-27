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
import ru.parking.model.ParkingSession;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(SessionRepository.class)
@Slf4j
class SessionRepositoryTest {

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

    private SessionRepository sessionRepository;

    @BeforeEach
    void setUp() {
        sessionRepository = new SessionRepository(jdbcTemplate);

        // Создание таблиц
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS owners (" +
                             "id SERIAL PRIMARY KEY, full_name VARCHAR(200), phone VARCHAR(20), " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, is_deleted BOOLEAN DEFAULT FALSE)");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS cars (" +
                             "id SERIAL PRIMARY KEY, plate_number VARCHAR(20) UNIQUE, brand VARCHAR(100), " +
                             "owner_id INT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, is_deleted BOOLEAN DEFAULT FALSE)");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS spots (" +
                             "id SERIAL PRIMARY KEY, lot_id INT, spot_number VARCHAR(10), " +
                             "status VARCHAR(20) DEFAULT 'free', is_deleted BOOLEAN DEFAULT FALSE)");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS parking_sessions (" +
                             "id SERIAL PRIMARY KEY, spot_id INT, car_id INT, " +
                             "start_time TIMESTAMP, end_time TIMESTAMP, " +
                             "total_price DECIMAL, status VARCHAR(20), is_paid BOOLEAN, " +
                             "is_deleted BOOLEAN, created_at TIMESTAMP, updated_at TIMESTAMP)");

        // Очистка таблиц
        jdbcTemplate.execute("TRUNCATE TABLE parking_lots RESTART IDENTITY CASCADE");
        jdbcTemplate.execute("TRUNCATE TABLE cars RESTART IDENTITY CASCADE ");
        jdbcTemplate.execute("TRUNCATE TABLE owners RESTART IDENTITY CASCADE");
        jdbcTemplate.execute("TRUNCATE TABLE spots RESTART IDENTITY CASCADE ");

        // Сброс последовательности ID
        jdbcTemplate.execute("ALTER SEQUENCE parking_sessions_id_seq RESTART WITH 1");

        // Базовые данные
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Тестовый Владелец', '+7 999 111 22 33')");
        jdbcTemplate.update("INSERT INTO cars (id, plate_number, brand, owner_id) VALUES (1, 'TEST001', 'Test Brand', 1)");
        jdbcTemplate.update("INSERT INTO spots (id, lot_id, spot_number) VALUES (1, 1, 'A1')");
        jdbcTemplate.update("INSERT INTO spots (id, lot_id, spot_number) VALUES (2, 1, 'A2')");
    }

    // ========== SAVE TESTS ==========

    @Test
    void save_ShouldCreateNewSession() {
        // Given
        ParkingSession session = new ParkingSession();
        session.setSpotId(2L);
        session.setCarId(1L);
        session.setStartTime(LocalDateTime.now().plusDays(5));
        session.setEndTime(LocalDateTime.now().plusDays(6));
        session.setTotalPrice(200.0);
        session.setStatus("occupied");
        session.setIsPaid(true);

        // When
        ParkingSession saved = sessionRepository.save(session);

        // Then
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getSpotId()).isEqualTo(2L);
        assertThat(saved.getCarId()).isEqualTo(1L);
    }

    // ========== FIND BY ID TESTS ==========

    @Test
    void findById_WhenExists_ShouldReturnSession() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, total_price, " +
                            "status, is_paid, is_deleted) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day', 100, 'booked', false, false)");

        // When
        ParkingSession session = sessionRepository.findById(1L);
        log.info("Session = {}", session);
        // Then
        assertThat(session).isNotNull();
        assertThat(session.getId()).isEqualTo(1L);
    }

    @Test
    void findById_WhenNotExists_ShouldReturnNull() {
        // When
        ParkingSession session = sessionRepository.findById(999L);

        // Then
        assertThat(session).isNull();
    }

    @Test
    void findById_WhenDeleted_ShouldReturnNull() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day')");
        jdbcTemplate.update("UPDATE parking_sessions SET is_deleted = true WHERE id = 1");

        // When
        ParkingSession session = sessionRepository.findById(1L);

        // Then
        assertThat(session).isNull();
    }

    // ========== FIND ACTIVE BY LOT ID TESTS ==========

    @Test
    void findActiveByLotId_ShouldReturnOnlyActiveSessions() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_deleted) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day', false)");
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_deleted) " +
                            "VALUES (2, 2, 1, NOW() - INTERVAL '2 days', NOW() - INTERVAL '1 day', false)");

        // When
        List<ParkingSession> sessions = sessionRepository.findActiveByLotId(1L);

        // Then
        assertThat(sessions).isNotEmpty();
    }

    // ========== FIND ALL BY SPOT ID TESTS ==========

    @Test
    void findAllBySpotId_ShouldReturnSessionsForSpot() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_deleted) " +
                            "VALUES (1, 1, 1, NOW() - INTERVAL '1 day', NOW() + INTERVAL '1 day', false)");
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_deleted) " +
                            "VALUES (2, 1, 1, NOW() + INTERVAL '2 days', NOW() + INTERVAL '3 days', false)");

        // When
        List<ParkingSession> sessions = sessionRepository.findAllBySpotId(1L);

        // Then
        assertThat(sessions).hasSize(2);
    }

    // ========== MARK AS PAID TESTS ==========

    @Test
    void markAsPaid_ShouldUpdatePaymentStatus() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_paid, " +
                            "is_deleted) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day', false, false)");

        // When
        sessionRepository.markAsPaid(1L);

        // Then
        ParkingSession session = sessionRepository.findById(1L);
        assertThat(session.getIsPaid()).isTrue();
    }

    // ========== DELETE (SOFT DELETE) TESTS ==========

    @Test
    void delete_ShouldSoftDeleteSessionAndReturnSpotId() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_deleted) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day', false)");

        // When
        Long spotId = sessionRepository.delete(1L);

        // Then
        assertThat(spotId).isEqualTo(1L);

        ParkingSession deleted = sessionRepository.findById(1L);
        assertThat(deleted).isNull();
    }

    // ========== UPDATE CAR ID TESTS ==========

    @Test
    void updateCarId_ShouldChangeCarAssociation() {
        // Given
        jdbcTemplate.update("INSERT INTO cars (id, plate_number, brand, owner_id) VALUES (2, 'TEST002', 'New Brand', 1)");
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_deleted) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day', false)");

        ParkingSession session = sessionRepository.findById(1L);
        Long newCarId = 2L;

        // When
        sessionRepository.updateCarId(newCarId, session);

        // Then
        ParkingSession updated = sessionRepository.findById(1L);
        assertThat(updated.getCarId()).isEqualTo(newCarId);
    }

    // ========== UPDATE SESSION FIELDS TESTS ==========

    @Test
    void updateSessionFields_ShouldUpdateEditableFields() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, total_price, " +
                            "status, is_paid, is_deleted) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day', 100, 'booked', false, false)");

        ParkingSession session = sessionRepository.findById(1L);
        session.setEndTime(LocalDateTime.now().plusDays(2));
        session.setTotalPrice(200.0);
        session.setIsPaid(true);
        session.setStatus("occupied");

        // When
        sessionRepository.updateSessionFields(session);

        // Then
        ParkingSession updated = sessionRepository.findById(1L);
        assertThat(updated.getTotalPrice()).isEqualTo(200.0);
        assertThat(updated.getIsPaid()).isTrue();
        assertThat(updated.getStatus()).isEqualTo("occupied");
    }

    // ========== FIND ALL SESSIONS WITH FILTER TESTS ==========

    @Test
    void findAllSessions_ShouldReturnFilteredResults() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, total_price, " +
                            "is_paid, is_deleted) " +
                            "VALUES (1, 1, 1, '2026-05-01 10:00:00', '2026-05-02 10:00:00', 100, true, false)");
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, total_price, " +
                            "is_paid, is_deleted) " +
                            "VALUES (2, 1, 1, '2026-05-10 10:00:00', '2026-05-11 10:00:00', 100, false, false)");

        // When
        List<ParkingSession> sessions = sessionRepository.findAllSessions(
                null, null, null, null,
                LocalDateTime.of(2026, 5, 1, 0, 0),
                LocalDateTime.of(2026, 5, 15, 23, 59),
                "id", "asc", 10, 0
        );

        // Then
        assertThat(sessions).hasSize(2);
    }

    @Test
    void findAllSessions_WithCarNumberFilter_ShouldReturnMatchingSessions() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_deleted) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day', false)");

        // When
        List<ParkingSession> sessions = sessionRepository.findAllSessions(
                null, "TEST001", null, null,
                null, null,
                "id", "asc", 10, 0
        );

        // Then
        assertThat(sessions).hasSize(1);
    }

    @Test
    void findAllSessions_WithOwnerNameFilter_ShouldReturnMatchingSessions() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_deleted) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day', false)");

        // When
        List<ParkingSession> sessions = sessionRepository.findAllSessions(
                null, null, "Тестовый", null,
                null, null,
                "id", "asc", 10, 0
        );

        // Then
        assertThat(sessions).hasSize(1);
    }

    // ========== COUNT ALL SESSIONS TESTS ==========

    @Test
    void countAllSessions_ShouldReturnTotalCount() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_deleted) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day', false)");
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_deleted) " +
                            "VALUES (2, 1, 1, NOW(), NOW() + INTERVAL '1 day', false)");

        // When
        int count = sessionRepository.countAllSessions(null, null, null, null, null, null);

        // Then
        assertThat(count).isEqualTo(2);
    }

    @Test
    void countAllSessions_WithFilters_ShouldReturnFilteredCount() {
        // Given
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_paid, " +
                            "is_deleted) " +
                            "VALUES (1, 1, 1, NOW(), NOW() + INTERVAL '1 day', true,false)");
        jdbcTemplate.update("INSERT INTO parking_sessions (id, spot_id, car_id, start_time, end_time, is_paid, " +
                            "is_deleted) " +
                            "VALUES (2, 1, 1, NOW(), NOW() + INTERVAL '1 day', false, false)");

        // When
        int count = sessionRepository.countAllSessions(null, null, null, true, null, null);

        // Then
        assertThat(count).isEqualTo(1);
    }

}
