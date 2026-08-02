package com.ecommerce.demo.service;

import com.ecommerce.demo.dto.AddressRequest;
import com.ecommerce.demo.dto.AddressResponse;
import com.ecommerce.demo.exception.ResourceNotFoundException;
import com.ecommerce.demo.model.Address;
import com.ecommerce.demo.model.User;
import com.ecommerce.demo.repository.AddressRepository;
import com.ecommerce.demo.repository.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AddressService {

	private final AddressRepository addressRepository;
	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public List<AddressResponse> findAllForUser(Long userId) {
		ensureUserExists(userId);
		return addressRepository.findByUserId(userId).stream()
				.map(AddressResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public AddressResponse findByIdForUser(Long userId, Long addressId) {
		return AddressResponse.from(getAddressOrThrow(userId, addressId));
	}

	public AddressResponse create(Long userId, AddressRequest request) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

		Address address = Address.builder()
				.street(request.getStreet())
				.city(request.getCity())
				.state(request.getState())
				.postalCode(request.getPostalCode())
				.country(request.getCountry())
				.user(user)
				.build();

		return AddressResponse.from(addressRepository.save(address));
	}

	public AddressResponse update(Long userId, Long addressId, AddressRequest request) {
		Address address = getAddressOrThrow(userId, addressId);

		address.setStreet(request.getStreet());
		address.setCity(request.getCity());
		address.setState(request.getState());
		address.setPostalCode(request.getPostalCode());
		address.setCountry(request.getCountry());

		return AddressResponse.from(addressRepository.save(address));
	}

	public void delete(Long userId, Long addressId) {
		Address address = getAddressOrThrow(userId, addressId);
		addressRepository.delete(address);
	}

	private void ensureUserExists(Long userId) {
		if (!userRepository.existsById(userId)) {
			throw new ResourceNotFoundException("User not found with id: " + userId);
		}
	}

	private Address getAddressOrThrow(Long userId, Long addressId) {
		return addressRepository.findByIdAndUserId(addressId, userId)
				.orElseThrow(() -> new ResourceNotFoundException(
						"Address not found with id: " + addressId + " for user: " + userId));
	}
}
