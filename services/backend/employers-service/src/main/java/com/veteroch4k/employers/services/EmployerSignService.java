package com.veteroch4k.employers.services;

import com.veteroch4k.employers.models.Employer;
import com.veteroch4k.employers.models.EmployerSign;
import com.veteroch4k.employers.models.commands.SignOrderCommand;
import com.veteroch4k.employers.repositories.EmployerRepository;
import com.veteroch4k.employers.repositories.EmployerSignRepository;
import com.veteroch4k.firm.starter.exceptions.ResourceNotFoundException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
@Slf4j
public class EmployerSignService {

    private final EmployerSignRepository employerSignRepository;
    private final EmployerRepository employerRepository;

    @Transactional
    public void processSign(SignOrderCommand command) {

        if(employerSignRepository.existsByOrderId(command.orderId())) {
            log.info("Заказ orderId={} уже был подписан ранее, пропускает повторную запись", command.orderId());
            return;
        }

        Employer employer = employerRepository.findRandom().orElseThrow(() -> {
            log.warn("Таблица сотрудников пуста при попытке получения случайного сотрудника");

            return new ResourceNotFoundException("Нет доступных сотрудников для подписи заказа " + command.orderId());
        });

        EmployerSign sign = new EmployerSign(command.orderId(), employer);

        employerSignRepository.save(sign);

    }
}
