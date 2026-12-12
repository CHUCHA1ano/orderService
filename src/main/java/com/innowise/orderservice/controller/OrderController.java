package com.innowise.orderservice.controller;

import com.innowise.orderservice.exception.MissingClaimException;
import com.innowise.orderservice.model.dto.OrderCreateDto;
import com.innowise.orderservice.model.dto.OrderResponseDto;
import com.innowise.orderservice.model.dto.OrderUpdateDto;
import com.innowise.orderservice.model.entity.OrderStatus;
import com.innowise.orderservice.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    /**
     * Task-compliant claim denoting the authenticated user id. authService emits
     * it alongside the standard {@code sub} claim; it is the only source of the
     * order owner, so no userService lookup by email is needed.
     */
    private static final String USER_ID_CLAIM = "user_id";

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponseDto> create(Authentication authentication,
                                                   @Valid @RequestBody OrderCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.create(userIdClaim(authentication), dto));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @access.isOrderOwner(#id, authentication)")
    public ResponseEntity<OrderResponseDto> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.getById(id));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<OrderResponseDto>> getAll(
            @RequestParam(required = false) OffsetDateTime startDate,
            @RequestParam(required = false) OffsetDateTime endDate,
            @RequestParam(required = false) List<OrderStatus> status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(orderService.getAll(startDate, endDate, status, pageable));
    }

    /**
     * Orders of one user. Kept under /api/orders (not /api/users/{id}/orders)
     * because the gateway routes /api/users/** to userService.
     */
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasRole('ADMIN') or @access.isSelf(#userId, authentication)")
    public ResponseEntity<Page<OrderResponseDto>> getAllByUserId(
            @PathVariable UUID userId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return ResponseEntity.ok(orderService.getAllByUserId(userId, pageable));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @access.isOrderOwner(#id, authentication)")
    public ResponseEntity<OrderResponseDto> update(@PathVariable UUID id,
                                                   @Valid @RequestBody OrderUpdateDto dto,
                                                   Authentication authentication) {
        return ResponseEntity.ok(orderService.update(id, dto, isAdmin(authentication)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @access.isOrderOwner(#id, authentication)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        orderService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static UUID userIdClaim(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            String value = jwtAuthentication.getToken().getClaimAsString(USER_ID_CLAIM);
            if (value != null && !value.isBlank()) {
                try {
                    return UUID.fromString(value);
                } catch (IllegalArgumentException ex) {
                    throw new MissingClaimException("The user_id claim is not a valid UUID");
                }
            }
        }
        throw new MissingClaimException("The access token does not contain a user_id claim");
    }

    private static boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
