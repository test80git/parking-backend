package ru.parking.model;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Owner {
    private Long id;
    private String fullName;
    private String phone;
    private LocalDateTime createdAt;
    private Boolean isDeleted;
}
