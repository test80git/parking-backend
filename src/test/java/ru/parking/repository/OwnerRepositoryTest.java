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
import ru.parking.model.Owner;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(OwnerRepository.class)
class OwnerRepositoryTest {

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

    private OwnerRepository ownerRepository;

    @BeforeEach
    void setUp() {
        ownerRepository = new OwnerRepository(jdbcTemplate);

        // Создание таблиц
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS owners (" +
                             "id SERIAL PRIMARY KEY, full_name VARCHAR(200), phone VARCHAR(20), " +
                             "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, is_deleted BOOLEAN DEFAULT FALSE)");

        // Очистка
        jdbcTemplate.execute("TRUNCATE TABLE owners RESTART IDENTITY CASCADE");
    }

    // ========== FIND ALL TESTS ==========

    @Test
    void findAll_ShouldReturnAllOwners() {
        // Given
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Иван Петров', '+7 999 111 22 33')");
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (2, 'Петр Сидоров', '+7 999 444 55 66')");

        // When
        List<Owner> owners = ownerRepository.findAll();

        // Then
        assertThat(owners).hasSize(2);
    }

    // ========== SEARCH BY FULL NAME TESTS ==========

    @Test
    void searchByFullName_ShouldReturnMatchingOwners() {
        // Given
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Иван Петров', '+7 999 111 22 33')");
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (2, 'Иван Сидоров', '+7 999 444 55 66')");

        // When
        List<Owner> owners = ownerRepository.searchByFullName("Иван");

        // Then
        assertThat(owners).hasSize(2);
    }

    @Test
    void searchByFullName_WhenNoMatches_ShouldReturnEmptyList() {
        // Given
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Иван Петров', '+7 999 111 22 33')");

        // When
        List<Owner> owners = ownerRepository.searchByFullName("Петя");

        // Then
        assertThat(owners).isEmpty();
    }

    // ========== FIND BY PHONE TESTS ==========

    @Test
    void findByPhone_WhenExists_ShouldReturnOwner() {
        // Given
        String phone = "+7 999 111 22 33";
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Иван Петров', ?)", phone);

        // When
        Owner owner = ownerRepository.findByPhone(phone);

        // Then
        assertThat(owner).isNotNull();
        assertThat(owner.getFullName()).isEqualTo("Иван Петров");
    }

    @Test
    void findByPhone_WhenNotExists_ShouldReturnNull() {
        // When
        Owner owner = ownerRepository.findByPhone("+7 999 000 00 00");

        // Then
        assertThat(owner).isNull();
    }

    // ========== INSERT TESTS ==========

    @Test
    void insert_ShouldCreateNewOwner() {
        // Given
        String fullName = "Новый Владелец";
        String phone = "+7 999 888 77 66";

        // When
        Owner owner = ownerRepository.insert(fullName, phone);

        // Then
        assertThat(owner.getId()).isNotNull();
        assertThat(owner.getFullName()).isEqualTo(fullName);
        assertThat(owner.getPhone()).isEqualTo(phone);
    }

    // ========== UPDATE TESTS ==========

    @Test
    void update_ShouldUpdateOwnerFields() {
        // Given
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Старое Имя', '+7 999 111 22 33')");

        Owner owner = new Owner();
        owner.setId(1L);
        owner.setFullName("Новое Имя");
        owner.setPhone("+7 999 999 99 99");

        // When
        ownerRepository.update(owner);

        // Then
        Owner updated = ownerRepository.findById(1L);
        assertThat(updated.getFullName()).isEqualTo("Новое Имя");
        assertThat(updated.getPhone()).isEqualTo("+7 999 999 99 99");
    }

    @Test
    void updateByPhone_ShouldUpdateOwnerName() {
        // Given
        String phone = "+7 999 111 22 33";
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Старое Имя', ?)", phone);

        // When
        ownerRepository.update(phone, "Новое Имя");

        // Then
        Owner updated = ownerRepository.findByPhone(phone);
        assertThat(updated.getFullName()).isEqualTo("Новое Имя");
    }

    // ========== FIND BY ID TESTS ==========

    @Test
    void findById_WhenExists_ShouldReturnOwner() {
        // Given
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Иван Петров', '+7 999 111 22 33')");

        // When
        Owner owner = ownerRepository.findById(1L);

        // Then
        assertThat(owner).isNotNull();
        assertThat(owner.getId()).isEqualTo(1L);
    }

    @Test
    void findById_WhenNotExists_ShouldReturnNull() {
        // When
        Owner owner = ownerRepository.findById(999L);

        // Then
        assertThat(owner).isNull();
    }

    @Test
    void findById_WhenDeleted_ShouldReturnNull() {
        // Given
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Иван Петров', '+7 999 111 22 33')");
        ownerRepository.softDelete(1L);

        // When
        Owner owner = ownerRepository.findById(1L);

        // Then
        assertThat(owner).isNull();
    }

    // ========== FIND ALL NOT DELETED TESTS ==========

    @Test
    void findAllNotDeleted_ShouldIgnoreSoftDeletedOwners() {
        // Given
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Активный', '+7 999 111 22 33')");
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (2, 'Удаленный', '+7 999 444 55 66')");
        ownerRepository.softDelete(2L);

        // When
        List<Owner> owners = ownerRepository.findAllNotDeleted();

        // Then
        assertThat(owners).hasSize(1);
        assertThat(owners.getFirst().getFullName()).isEqualTo("Активный");
    }

    // ========== SOFT DELETE TESTS ==========

    @Test
    void softDelete_ShouldMarkOwnerAsDeleted() {
        // Given
        jdbcTemplate.update("INSERT INTO owners (id, full_name, phone) VALUES (1, 'Для Удаления', '+7 999 111 22 33')");

        // When
        ownerRepository.softDelete(1L);

        // Then
        Owner deleted = ownerRepository.findById(1L);
        assertThat(deleted).isNull();
    }
}