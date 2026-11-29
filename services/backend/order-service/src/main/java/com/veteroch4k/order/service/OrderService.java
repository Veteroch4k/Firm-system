package com.veteroch4k.order.service;

import com.veteroch4k.firm.starter.exceptions.ResourceNotFoundException;
import com.veteroch4k.order.dto.orderDTO.OrderRequestDTO;
import com.veteroch4k.order.dto.orderDTO.OrderResponseDTO;
import com.veteroch4k.order.model.Order;
import com.veteroch4k.order.model.OrderStatus;
import com.veteroch4k.order.model.event.OrderCreatedEvent;
import com.veteroch4k.order.repository.OrderRepository;
import java.time.LocalDate;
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
public class OrderService {

  private final KafkaProducerService kafkaProducerService;
  private final OrderRepository orderRepository;


  public Page<OrderResponseDTO> findPageOrders(Pageable pageable) {

    return orderRepository.findAll(pageable).map(OrderResponseDTO::new);
  }


  public Page<OrderResponseDTO> findOrdersByOrderingDate(LocalDate date, Pageable pageable) {

    return orderRepository.findByOrderDate(date, pageable).map(OrderResponseDTO::new);
  }

  public Page<OrderResponseDTO> findByOrdersByDateBetween(LocalDate start, LocalDate end, Pageable pageable) {

    if(start.isAfter(end)) {
      log.warn("Попытка поиска заказов с некорректным диапазоном дат: start={}, end={}", start, end);
      throw new IllegalArgumentException("Дата начала не может быть позже даты окончания");
    }

    return orderRepository.findByOrderDateBetween(start, end, pageable).map(OrderResponseDTO::new);

  }

  public OrderResponseDTO findOrderById(Long id) {

    Order order = orderRepository.findById(id)
            .orElseThrow(() -> {
              log.warn("Заказ с ID {} не найден при запросе по ID", id);
                return new ResourceNotFoundException("Заказ с ID " + id + " не найден");
            });

    return new OrderResponseDTO(order);
  }

  @Transactional(readOnly = false)
  public OrderResponseDTO createOrder(OrderRequestDTO orderRequest) {

    log.info("Начало создания заказа для продукта ID: {}", orderRequest.productId());

    LocalDate today = LocalDate.now();

    Order order = new Order(
            orderRequest.productId(),
            orderRequest.productQuantity(),
            today,
            today.plusDays(10),
            OrderStatus.PENDING
    );

    orderRepository.save(order);



    log.info("Заказ успешно сохранен в БД. ID: {}", order.getId());


    OrderCreatedEvent event = new OrderCreatedEvent(order.getId(), order.getProductId(), order.getProductQuantity());

    kafkaProducerService.sendOrderCreatedEvent(event); /** Кафка внутри транзакции... пум пурум */

    log.debug("Событие OrderCreatedEvent отправлено в Kafka: {}", event);

    return new OrderResponseDTO(order);


  }

  @Transactional(readOnly = false)
  public void completeOrder(Long orderId) {

    Order order = orderRepository.findById(orderId).orElseThrow(() -> {
      log.warn("Заказ с ID: {} не найден при подтверждении заказа", orderId);
      return new ResourceNotFoundException("Заказ с ID:" + orderId + " не найден при подтверждении заказа");
    });

    if(order.getOrderStatus() == OrderStatus.COMPLETED) return;

    order.setOrderStatus(OrderStatus.COMPLETED);

  }
}
