package com.ecommerce.demo.service;

import com.ecommerce.demo.dto.CartItemRequest;
import com.ecommerce.demo.dto.CartResponse;
import com.ecommerce.demo.exception.InsufficientStockException;
import com.ecommerce.demo.exception.ResourceNotFoundException;
import com.ecommerce.demo.model.Cart;
import com.ecommerce.demo.model.CartItem;
import com.ecommerce.demo.model.Product;
import com.ecommerce.demo.model.User;
import com.ecommerce.demo.repository.CartRepository;
import com.ecommerce.demo.repository.ProductRepository;
import com.ecommerce.demo.repository.UserRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

	private final CartRepository cartRepository;
	private final UserRepository userRepository;
	private final ProductRepository productRepository;

	@Transactional(readOnly = true)
	public CartResponse getCart(Long userId) {
		return CartResponse.from(getOrCreateCart(userId));
	}

	public CartResponse addItem(Long userId, CartItemRequest request) {
		Cart cart = getOrCreateCart(userId);
		Product product = getProductOrThrow(request.getProductId());

		Optional<CartItem> existingItem = findItem(cart, request.getProductId());
		int newQuantity = existingItem.map(item -> item.getQuantity() + request.getQuantity())
				.orElse(request.getQuantity());
		ensureInStock(product, newQuantity);

		if (existingItem.isPresent()) {
			existingItem.get().setQuantity(newQuantity);
		} else {
			cart.getItems().add(CartItem.builder()
					.cart(cart)
					.product(product)
					.quantity(request.getQuantity())
					.build());
		}

		return CartResponse.from(cartRepository.saveAndFlush(cart));
	}

	public CartResponse updateItemQuantity(Long userId, Long productId, Integer quantity) {
		Cart cart = getOrCreateCart(userId);
		CartItem item = getItemOrThrow(cart, productId);

		ensureInStock(item.getProduct(), quantity);
		item.setQuantity(quantity);

		return CartResponse.from(cartRepository.saveAndFlush(cart));
	}

	public CartResponse removeItem(Long userId, Long productId) {
		Cart cart = getOrCreateCart(userId);
		CartItem item = getItemOrThrow(cart, productId);

		cart.getItems().remove(item);

		return CartResponse.from(cartRepository.saveAndFlush(cart));
	}

	public CartResponse clearCart(Long userId) {
		Cart cart = getOrCreateCart(userId);
		cart.getItems().clear();

		return CartResponse.from(cartRepository.saveAndFlush(cart));
	}

	private Cart getOrCreateCart(Long userId) {
		return cartRepository.findByUserId(userId)
				.orElseGet(() -> {
					User user = userRepository.findById(userId)
							.orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
					return cartRepository.save(Cart.builder().user(user).build());
				});
	}

	private Product getProductOrThrow(Long productId) {
		return productRepository.findById(productId)
				.orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));
	}

	private Optional<CartItem> findItem(Cart cart, Long productId) {
		return cart.getItems().stream()
				.filter(item -> item.getProduct().getId().equals(productId))
				.findFirst();
	}

	private CartItem getItemOrThrow(Cart cart, Long productId) {
		return findItem(cart, productId)
				.orElseThrow(() -> new ResourceNotFoundException("Product not found in cart: " + productId));
	}

	private void ensureInStock(Product product, int quantity) {
		if (quantity > product.getStockQuantity()) {
			throw new InsufficientStockException(
					"Only " + product.getStockQuantity() + " units of " + product.getName() + " are in stock");
		}
	}
}
