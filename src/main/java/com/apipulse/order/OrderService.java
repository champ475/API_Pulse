package com.apipulse.order;

import com.apipulse.common.exception.BadRequestException;
import com.apipulse.common.exception.ResourceNotFoundException;
import com.apipulse.order.dto.OrderItemRequest;
import com.apipulse.order.dto.OrderRequest;
import com.apipulse.order.dto.OrderResponse;
import com.apipulse.product.Product;
import com.apipulse.product.ProductRepository;
import com.apipulse.user.Role;
import com.apipulse.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    @Transactional
    public OrderResponse createOrder(User currentUser, OrderRequest request) {
        Order order = Order.builder()
                .user(currentUser)
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Product", itemRequest.productId()));

            if (product.getStock() < itemRequest.quantity()) {
                throw new BadRequestException("Insufficient stock for product: " + product.getName());
            }
            product.setStock(product.getStock() - itemRequest.quantity());
            productRepository.save(product);

            OrderItem item = OrderItem.builder()
                    .product(product)
                    .quantity(itemRequest.quantity())
                    .unitPrice(product.getPrice())
                    .build();
            order.addItem(item);
            total = total.add(item.getSubtotal());
        }
        order.setTotalAmount(total);

        return OrderResponse.from(orderRepository.save(order));
    }

    public Page<OrderResponse> findMyOrders(User currentUser, Pageable pageable) {
        return orderRepository.findByUserId(currentUser.getId(), pageable).map(OrderResponse::from);
    }

    public Page<OrderResponse> findAll(OrderStatus status, Long userId, Pageable pageable) {
        return orderRepository.findAll(OrderSpecifications.filter(status, userId), pageable).map(OrderResponse::from);
    }

    public OrderResponse findById(Long id, User currentUser) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Order", id));
        assertAccess(order, currentUser);
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus status) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Order", id));
        order.setStatus(status);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse cancelOrder(Long id, User currentUser) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Order", id));
        assertAccess(order, currentUser);

        if (order.getStatus() != OrderStatus.PENDING && currentUser.getRole() != Role.ADMIN) {
            throw new BadRequestException("Only pending orders can be cancelled");
        }

        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            product.setStock(product.getStock() + item.getQuantity());
            productRepository.save(product);
        }

        order.setStatus(OrderStatus.CANCELLED);
        return OrderResponse.from(orderRepository.save(order));
    }

    private void assertAccess(Order order, User currentUser) {
        boolean isOwner = order.getUser().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You do not have access to this order");
        }
    }
}
