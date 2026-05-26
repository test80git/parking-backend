package ru.parking.service;

import ru.parking.model.Owner;

import java.util.List;

public interface OwnerService {
    List<Owner> findAll();

    /**
     * Найти или создать владельца
     */
    Owner findOrCreate(String fullName, String phone);

    List<Owner> searchByFullName(String query);

}
