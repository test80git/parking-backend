package ru.parking.controller;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.parking.model.Owner;
import ru.parking.service.OwnerService;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class OwnerController {
    private static final Logger log = LoggerFactory.getLogger(OwnerController.class);

    private final OwnerService ownerService;

    // Получить всех владельцев
    @GetMapping("/owners")
    public List<Owner> getOwners() {
        log.info("Start getOwners");
        return ownerService.findAll();
    }

    // Поиск владельцев по ФИО
    @GetMapping("/owners/search")
    public List<Owner> searchOwners(@RequestParam String query) {
        log.info("Start searchOwners");
        return ownerService.searchByFullName(query);
    }
}
