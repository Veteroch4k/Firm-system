package com.veteroch4k.product.services;

import com.veteroch4k.firm.starter.exceptions.ResourceNotFoundException;
import com.veteroch4k.product.dto.drawing.DrawingResponse;
import com.veteroch4k.product.models.Drawing;
import com.veteroch4k.product.repositories.DrawingRepository;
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
public class DrawingService {

    private final DrawingRepository drawingRepository;


    public Page<DrawingResponse> findAllDrawings(Pageable pageable) {

        return drawingRepository.findAll(pageable).map(this::toResponse);
    }

    public DrawingResponse findDrawingById(Long id) {

        Drawing drawing = drawingRepository.findById(id).orElseThrow(() -> {

            log.warn("Чертёж с ID: {} не найден при запросе по ID", id);

            return new ResourceNotFoundException("Чертеж с заданным id: " + id + " не найден.");
        });

        return toResponse(drawing);
    }

    private DrawingResponse toResponse(Drawing drawing) {
        return new DrawingResponse(
                drawing.getId(),
                drawing.getOperationId(),
                drawing.getFactoryId()
        );
    }
}
