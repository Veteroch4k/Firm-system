package com.veteroch4k.employers.services;

import com.veteroch4k.employers.dto.EmployerResponse;
import com.veteroch4k.employers.models.Employer;
import com.veteroch4k.employers.repositories.EmployerRepository;
import com.veteroch4k.firm.starter.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployerService {

    private final EmployerRepository repository;

    public Page<EmployerResponse> findAllEmployers(Pageable of) {

        return repository.findAll(of).map(this::toResponse);

    }

    public EmployerResponse findEmployerById(Long id) {

        Employer employer = repository.findById(id).orElseThrow(() -> {
            log.warn("Сотрудник с ID: {} не найден", id);

            return new ResourceNotFoundException("Сотрудика с ID: " + id + " не существует");
        });

        return toResponse(employer);
    }


    public EmployerResponse getRandomEmployer() {

        log.debug("Получение случайного сотрудника!");


        Employer randomEmployer = repository.findRandom().orElseThrow(() -> {
            log.warn("Таблица сотрудников пуста при попытке получения случайного сотрудника");

            return new ResourceNotFoundException("Таблица сотрудников пуста при попытке получения случайного сотрудника");

        });

        return toResponse(randomEmployer);
    }


    private EmployerResponse toResponse(Employer employer) {

        return new EmployerResponse(
                employer.getId(),
                employer.getName()
        );

    }


}
