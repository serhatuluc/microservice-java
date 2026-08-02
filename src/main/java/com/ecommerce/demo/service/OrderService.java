package com.ecommerce.demo.service;

import com.ecommerce.demo.dto.OrderRequest;
import com.ecommerce.demo.dto.OrderResponse;
import com.ecommerce.demo.exception.EmptyCartException;
import com.ecommerce.demo.exception.InsufficientStockException;
import com.ecommerce.demo.exception.InvalidOrderStateException;
import com.ecommerce.demo.exception.ResourceNotFoundException;
import com.ecommerce.demo.model.Address;
import com.ecommerce.demo.model.Cart;
import com.ecommerce.demo.model.CartItem;
import com.ecommerce.demo.model.Order;
import com.ecommerce.demo.model.OrderItem;
import com.ecommerce.demo.model.OrderStatus;
import com.ecommerce.demo.model.Product;
import com.ecommerce.demo.model.User;
import com.ecommerce.demo.repository.AddressRepository;
import com.ecommerce.demo.repository.CartRepository;
import com.ecommerce.demo.repository.OrderRepository;
import com.ecommerce.demo.repository.ProductRepository;
import com.ecommerce.demo.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrderService {

	private final OrderRepository orderRepository;
	private final CartRepository cartRepository;
	private final UserRepository userRepository;
	private final AddressRepository addressRepository;
	private final ProductRepository productRepository;

	@Transactional(readOnly = true)
	public List<OrderResponse> findAllForUser(Long userId) {
		return orderRepository.findByUserId(userId).stream()
				.map(OrderResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public OrderResponse findByIdForUser(Long userId, Long orderId) {
		return OrderResponse.from(getOrderOrThrow(userId, orderId));
	}

	public OrderResponse placeOrder(Long userId, OrderRequest request) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

		Address address = addressRepository.findByIdAndUserId(request.getAddressId(), userId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"Address not found with id: " + request.getAddressId() + " for user: " + userId));

		Cart cart = cartRepository.findByUserId(userId).orElse(null);
		if (cart == null || cart.getItems().isEmpty()) {
			throw new EmptyCartException("Cannot place an order with an empty cart");
		}

		Order order = Order.builder()
				.user(user)
				.address(address)
				.build();

		BigDecimal total = BigDecimal.ZERO;
		for (CartItem cartItem : cart.getItems()) {
			Product product = cartItem.getProduct();
			int quantity = cartItem.getQuantity();

			if (quantity > product.getStockQuantity()) {
				throw new InsufficientStockException(
						"Only " + product.getStockQuantity() + " units of " + product.getName() + " are in stock");
			}

			product.setStockQuantity(product.getStockQuantity() - quantity);
			productRepository.save(product);

			order.getItems().add(OrderItem.builder()
					.order(order)
					.product(product)
					.productName(product.getName())
					.unitPrice(product.getPrice())
					.quantity(quantity)
					.build());

			total = total.add(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
		}
		order.setTotalPrice(total);

		Order savedOrder = orderRepository.save(order);

		cart.getItems().clear();
		cartRepository.save(cart);

		return OrderResponse.from(savedOrder);
	}

	public OrderResponse cancelOrder(Long userId, Long orderId) {
		Order order = getOrderOrThrow(userId, orderId);

		if (order.getStatus() == OrderStatus.CANCELLED) {
			throw new InvalidOrderStateException("Order is already cancelled");
		}

		for (OrderItem item : order.getItems()) {
			Product product = item.getProduct();
			product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
			productRepository.save(product);
		}

		order.setStatus(OrderStatus.CANCELLED);
		return OrderResponse.from(orderRepository.saveAndFlush(order));
	}

	private Order getOrderOrThrow(Long userId, Long orderId) {
		return orderRepository.findByIdAndUserId(orderId, userId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"Order not found with id: " + orderId + " for user: " + userId));
	}
}
