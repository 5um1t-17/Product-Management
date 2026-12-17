package com.stockroom.service;

import com.stockroom.dto.Dtos.AuthView;
import com.stockroom.dto.Dtos.LoginRequest;
import com.stockroom.dto.Dtos.SignupRequest;
import com.stockroom.dto.Dtos.UserView;
import com.stockroom.exception.BusinessException;
import com.stockroom.exception.DuplicateResourceException;
import com.stockroom.exception.ResourceNotFoundException;
import com.stockroom.model.AppUser;
import com.stockroom.model.Cart;
import com.stockroom.model.Role;
import com.stockroom.model.RoleDefinition;
import com.stockroom.repo.CartRepository;
import com.stockroom.repo.RoleRepository;
import com.stockroom.repo.UserRepository;
import com.stockroom.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles user registration, authentication, and authenticated profile resolution.
 */
@Service
public class AuthService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final CartRepository carts;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(
            UserRepository users,
            RoleRepository roles,
            CartRepository carts,
            PasswordEncoder encoder,
            JwtService jwt) {
        this.users = users;
        this.roles = roles;
        this.carts = carts;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional
    public AuthView register(SignupRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("Email is already registered");
        }

        RoleDefinition userRole = resolveRole(Role.USER);
        AppUser user = new AppUser();
        user.name = request.name().trim();
        user.email = normalizedEmail;
        user.password = encoder.encode(request.password());
        user.role = userRole;
        user = users.save(user);

        Cart cart = new Cart();
        cart.user = user;
        carts.save(cart);

        return buildAuthView(user);
    }

    @Transactional(readOnly = true)
    public AuthView login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        AppUser user = users.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> BusinessException.unauthorized("Email or password is incorrect"));
        if (!encoder.matches(request.password(), user.password)) {
            throw BusinessException.unauthorized("Email or password is incorrect");
        }
        return buildAuthView(user);
    }

    @Transactional(readOnly = true)
    public UserView getCurrentUser(String email) {
        AppUser user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return DtoMapper.toUserView(user);
    }

    public Long resolveUserId(String email) {
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"))
                .id;
    }

    RoleDefinition resolveRole(Role role) {
        return roles.findByName(role)
                .orElseGet(() -> roles.save(new RoleDefinition(role)));
    }

    private AuthView buildAuthView(AppUser user) {
        String token = jwt.create(user.id, user.email, user.role.name.name());
        return new AuthView(token, DtoMapper.toUserView(user));
    }
}
