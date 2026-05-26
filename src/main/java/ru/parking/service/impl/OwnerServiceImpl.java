package ru.parking.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.parking.model.Owner;
import ru.parking.repository.OwnerRepository;
import ru.parking.service.OwnerService;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class OwnerServiceImpl implements OwnerService {
    private final OwnerRepository ownerRepository;

    @Override
    public List<Owner> findAll() {
        log.info("Start findAll");
        return ownerRepository.findAll();
    }

    @Override
    @Transactional(rollbackFor = Exception.class,
            timeout = 10)
    public Owner findOrCreate(String fullName, String phone) {
        log.info("Start findOrCreate by fullName : {} , phone : {}", fullName, phone);
        Owner existingOwner = ownerRepository.findByPhone(phone);
        if (existingOwner != null) {
            ownerRepository.update(phone, fullName);
            existingOwner.setFullName(fullName);
            return existingOwner;
        } else {
            return ownerRepository.insert(fullName, phone);
        }
    }

    @Override
    public List<Owner> searchByFullName(String query) {
        return ownerRepository.searchByFullName(query);
    }

}
