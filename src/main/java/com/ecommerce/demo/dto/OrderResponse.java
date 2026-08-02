package com.ecommerce.demo.dto;

import com.ecommerce.demo.model.Order;
import com.ecommerce.demo.model.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OrderResponse {

	private Long id;
	private Long userId;
	private Long addressId;
	private OrderStatus status;
	private List<OrderItemResponse> items;
	private BigDecimal totalPrice;
	private Instant createdAt;
	private Instant updatedAt;

	public static OrderResponse from(Order order) {
		return OrderResponse.builder()
				.id(order.getId())
				.userId(order.getUser().getId())
				.addressId(order.getAddress().getId())
				.status(order.getStatus())
				.items(order.getItems().stream().map(OrderItemResponse::from).toList())
				.totalPrice(order.getTotalPrice())
				.createdAt(order.getCreatedAt())
				.updatedAt(order.getUpdatedAt())
				.build();
	}
}
