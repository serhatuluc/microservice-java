package com.ecommerce.demo.model;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

	private Long id;
	private String firstName;
	private String lastName;
	private String email;
	private String password;
	private String phone;
	@Builder.Default
	private boolean active = true;
	private Instant createdAt;
	private Instant updatedAt;
}
