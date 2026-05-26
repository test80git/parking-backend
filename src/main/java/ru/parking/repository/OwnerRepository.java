package ru.parking.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.parking.model.Owner;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class OwnerRepository {

    private final JdbcTemplate jdbcTemplate;

    public List<Owner> findAll() {
        String sql = "SELECT id, full_name as fullName, phone, created_at as createdAt FROM owners WHERE is_deleted = false OR is_deleted IS NULL";
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(Owner.class));
    }

    public List<Owner> searchByFullName(String query) {
        String sql = "SELECT id, full_name as fullName, phone, created_at as createdAt FROM owners WHERE full_name ILIKE ?";
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(Owner.class), "%" + query + "%");
    }

    public Owner findByPhone(String phone) {
        String findSql = "SELECT id, full_name as fullName, phone, created_at as createdAt FROM owners WHERE phone = ?";
        List<Owner> owners = jdbcTemplate.query(findSql, new DataClassRowMapper<>(Owner.class), phone);
        return owners.isEmpty() ? null : owners.getFirst();
    }

    public void update(String phone, String fullName) {
        // Обновляем имя если изменилось
        String updateSql = "UPDATE owners SET full_name = ? WHERE phone = ?";
        jdbcTemplate.update(updateSql, fullName, phone);
    }

    public Owner insert(String fullName, String phone) {
        String insertSql = "INSERT INTO owners (full_name, phone) VALUES (?, ?) RETURNING id";
        Long id = jdbcTemplate.queryForObject(insertSql, Long.class, fullName, phone);
        Owner owner = new Owner();
        owner.setId(id);
        owner.setFullName(fullName);
        owner.setPhone(phone);
        return owner;
    }

    // Найти всех владельцев (не удалённых)
    public List<Owner> findAllNotDeleted() {
        String sql = "SELECT id, full_name as fullName, phone, created_at as createdAt FROM owners WHERE is_deleted = false OR is_deleted IS NULL ORDER BY id";
        return jdbcTemplate.query(sql, new DataClassRowMapper<>(Owner.class));
    }

    // Найти владельца по ID с проверкой is_deleted
    public Owner findById(Long id) {
        String sql = "SELECT id, full_name as fullName, phone, created_at as createdAt FROM owners WHERE id = ? AND (is_deleted = false OR is_deleted IS NULL)";
        List<Owner> owners = jdbcTemplate.query(sql, new DataClassRowMapper<>(Owner.class), id);
        return owners.isEmpty() ? null : owners.getFirst();
    }

    // Мягкое удаление владельца
    public void softDelete(Long id) {
        String sql = "UPDATE owners SET is_deleted = true WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }

    // Обновление владельца
    public void update(Owner owner) {
        String sql = "UPDATE owners SET full_name = ?, phone = ? WHERE id = ?";
        jdbcTemplate.update(sql, owner.getFullName(), owner.getPhone(), owner.getId());
    }

}
