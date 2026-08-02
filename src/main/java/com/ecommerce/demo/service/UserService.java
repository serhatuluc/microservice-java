package com.ecommerce.demo.service;

import com.ecommerce.demo.dto.UserRequest;
import com.ecommerce.demo.dto.UserResponse;
import com.ecommerce.demo.exception.DuplicateResourceException;
import com.ecommerce.demo.exception.ResourceNotFoundException;
import com.ecommerce.demo.model.User;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class UserService {

	private final ConcurrentHashMap<Long, User> users = new ConcurrentHashMap<>();
	private final AtomicLong idSequence = new AtomicLong(1);

	public List<UserResponse> findAll() {
		return users.values().stream()
				.sorted(Comparator.comparing(User::getId))
				.map(UserResponse::from)
				.toList();
	}

	public UserResponse findById(Long id) {
		return UserResponse.from(getUserOrThrow(id));
	}

	public UserResponse create(UserRequest request) {
		ensureEmailAvailable(request.getEmail(), null);

		Instant now = Instant.now();
		User user = User.builder()
				.id(idSequence.getAndIncrement())
				.firstName(request.getFirstName())
				.lastName(request.getLastName())
				.email(request.getEmail())
				.password(request.getPassword())
				.phone(request.getPhone())
				.active(Optional.ofNullable(request.getActive()).orElse(true))
				.createdAt(now)
				.updatedAt(now)
				.build();

		users.put(user.getId(), user);
		return UserResponse.from(user);
	}

	public UserResponse update(Long id, UserRequest request) {
		User user = getUserOrThrow(id);
		ensureEmailAvailable(request.getEmail(), id);

		applyRequest(user, request, true);
		user.setUpdatedAt(Instant.now());
		return UserResponse.from(user);
	}

	public UserResponse patch(Long id, UserRequest request) {
		User user = getUserOrThrow(id);

		Optional.ofNullable(request.getEmail())
				.ifPresent(email -> ensureEmailAvailable(email, id));

		applyRequest(user, request, false);
		user.setUpdatedAt(Instant.now());
		return UserResponse.from(user);
	}

	public void delete(Long id) {
		Optional.ofNullable(users.remove(id))
				.orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
	}

	private User getUserOrThrow(Long id) {
		return Optional.ofNullable(users.get(id))
				.orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
	}

	private void ensureEmailAvailable(String email, Long currentUserId) {
		boolean taken = users.values().stream()
				.filter(user -> user.getEmail().equalsIgnoreCase(email))
				.anyMatch(user -> currentUserId == null || !user.getId().equals(currentUserId));

		if (taken) {
			throw new DuplicateResourceException("Email already in use: " + email);
		}
	}

	private void applyRequest(User user, UserRequest request, boolean replaceAll) {
		if (replaceAll || request.getFirstName() != null) {
			user.setFirstName(request.getFirstName());
		}
		if (replaceAll || request.getLastName() != null) {
			user.setLastName(request.getLastName());
		}
		if (replaceAll || request.getEmail() != null) {
			user.setEmail(request.getEmail());
		}
		if (replaceAll || request.getPassword() != null) {
			user.setPassword(request.getPassword());
		}
		if (replaceAll || request.getPhone() != null) {
			user.setPhone(request.getPhone());
		}
		if (request.getActive() != null) {
			user.setActive(request.getActive());
		} else if (replaceAll) {
			user.setActive(true);
		}
	}
}
