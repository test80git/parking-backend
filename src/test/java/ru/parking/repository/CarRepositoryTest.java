package ru.parking.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.parking.model.Car;


import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(CarRepository.class)
class CarRepositoryTest {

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

    @Autowired
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    private CarRepository carRepository;

    @BeforeEach
    void setUp() {
        carRepository = new CarRepository(jdbcTemplate, namedParameterJdbcTemplate);

        // Создаём тестовые таблицы
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS owners (" +
                             "id SERIAL PRIMARY KEY, full_name VARCHAR(200), phone VARCHAR(20), " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, is_deleted BOOLEAN DEFAULT FALSE)");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS parking_sessions (" +
                             "id SERIAL PRIMARY KEY, spot_id INT, car_id INT, " +
                             "start_time TIMESTAMP, end_time TIMESTAMP, " +
                             "total_price DECIMAL, status VARCHAR(20), is_paid BOOLEAN, " +
                             "is_deleted BOOLEAN, created_at TIMESTAMP, updated_at TIMESTAMP)");

        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS cars (" +
                             "id SERIAL PRIMARY KEY, plate_number VARCHAR(20) UNIQUE, brand VARCHAR(100), " +
                             "owner_id INT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                             "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, is_deleted BOOLEAN DEFAULT FALSE)");

        // Очищаем таблицы в правильном порядке (сначала дочерние, потом родительские)
        jdbcTemplate.execute("TRUNCATE TABLE parking_sessions RESTART IDENTITY CASCADE");
        jdbcTemplate.execute("TRUNCATE TABLE cars RESTART IDENTITY CASCADE");
        jdbcTemplate.execute("TRUNCATE TABLE owners RESTART IDENTITY CASCADE");

        // Вставляем тестового владельца
        jdbcTemplate.update("INSERT INTO owners (id, full_name) VALUES (1, 'Test Owner')");
    }

    @Test
    void findAll_ShouldReturnAllCars() {
        // Given
        jdbcTemplate.update("INSERT INTO cars (id, plate_number, brand, owner_id) VALUES (1, 'TEST001', 'Test Brand', 1)");

        // When
        List<Car> cars = carRepository.findAll();

        // Then
        assertThat(cars).isNotEmpty();
        assertThat(cars.getFirst().getPlateNumber()).isEqualTo("TEST001");
    }

    @Test
    void findById_WhenCarExists_ShouldReturnCar() {
        // Given
        jdbcTemplate.update("INSERT INTO cars (id, plate_number, brand, owner_id) VALUES (1, 'TEST001', 'Test Brand', 1)");

        // When
        Car car = carRepository.findById(1L);

        // Then
        assertThat(car).isNotNull();
        assertThat(car.getId()).isEqualTo(1L);
    }

    @Test
    void findById_WhenCarNotExists_ShouldReturnNull() {
        // When
        Car car = carRepository.findById(999L);

        // Then
        assertThat(car).isNull();
    }

    @Test
    void insert_ShouldCreateNewCar() {
        // When
        Car car = carRepository.insert("NEW123", "New Brand", 1L);

        // Then
        assertThat(car.getId()).isNotNull();
        assertThat(car.getPlateNumber()).isEqualTo("NEW123");
    }

    @Test
    void softDelete_ShouldMarkCarAsDeleted() {
        // Given
        Car car = carRepository.insert("DELETE001", "To Delete", 1L);

        // When
        carRepository.softDelete(car.getId());

        // Then
        Car deleted = carRepository.findById(car.getId());
        assertThat(deleted).isNull();
    }
}