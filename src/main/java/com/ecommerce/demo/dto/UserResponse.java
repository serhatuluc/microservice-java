package com.ecommerce.demo.dto;

import com.ecommerce.demo.model.User;
import java.time.Instant;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserResponse {

	private Long id;
	private String firstName;
	private String lastName;
	private String email;
	private String phone;
	private boolean active;
	private Instant createdAt;
	private Instant updatedAt;

	public static UserResponse from(User user) {
		return UserResponse.builder()
				.id(user.getId())
				.firstName(user.getFirstName())
				.lastName(user.getLastName())
				.email(user.getEmail())
				.phone(user.getPhone())
				.active(user.isActive())
				.createdAt(user.getCreatedAt())
				.updatedAt(user.getUpdatedAt())
				.build();
	}
}
