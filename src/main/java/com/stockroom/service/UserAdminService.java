package com.stockroom.service;

import com.stockroom.dto.Dtos.CreateUserRequest;
import com.stockroom.dto.Dtos.UpdateUserRequest;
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
import java.util.Arrays;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Super-admin service for managing users and role assignments.
 */
@Service
public class UserAdminService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final CartRepository carts;
    private final PasswordEncoder encoder;

    public UserAdminService(
            UserRepository users,
            RoleRepository roles,
            CartRepository carts,
            PasswordEncoder encoder) {
        this.users = users;
        this.roles = roles;
        this.carts = carts;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UserView> listUsers() {
        return users.findAll().stream().map(DtoMapper::toUserView).toList();
    }

    @Transactional(readOnly = true)
    public UserView getUser(Long id) {
        return DtoMapper.toUserView(findUser(id));
    }

    @Transactional
    public UserView createUser(CreateUserRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        AppUser user = new AppUser();
        user.name = request.name().trim();
        user.email = email;
        user.password = encoder.encode(request.password());
        user.role = resolveRole(request.role());
        user = users.save(user);

        Cart cart = new Cart();
        cart.user = user;
        carts.save(cart);

        return DtoMapper.toUserView(user);
    }

    /** Keeps the configured bootstrap account in sync with the current environment values. */
    @Transactional
    public UserView synchronizeConfiguredUser(CreateUserRequest request) {
        String email = request.email().trim().toLowerCase();
        AppUser user = users.findFirstByRole_Name(request.role()).orElse(null);
        if (user == null) {
            if (users.existsByEmailIgnoreCase(email)) {
                throw new DuplicateResourceException("Configured email is already assigned to another account");
            }
            return createUser(request);
        }

        users.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.id.equals(user.id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Configured email is already assigned to another account");
                });
        user.name = request.name().trim();
        user.email = email;
        if (!encoder.matches(request.password(), user.password)) {
            user.password = encoder.encode(request.password());
        }
        user.role = resolveRole(request.role());
        return DtoMapper.toUserView(users.save(user));
    }

    @Transactional
    public UserView updateUser(Long id, UpdateUserRequest request) {
        AppUser user = findUser(id);
        String email = request.email().trim().toLowerCase();
        users.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.id.equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Email is already registered");
                });
        user.name = request.name().trim();
        user.email = email;
        return DtoMapper.toUserView(users.save(user));
    }

    @Transactional
    public UserView updateUserRole(Long id, Role newRole, Long actorUserId) {
        AppUser user = findUser(id);
        if (actorUserId != null && actorUserId.equals(id) && newRole != Role.SUPER_ADMIN) {
            throw BusinessException.invalid("Cannot demote your own SUPER_ADMIN account");
        }
        user.role = resolveRole(newRole);
        return DtoMapper.toUserView(users.save(user));
    }

    public List<Role> listRoles() {
        return Arrays.asList(Role.values());
    }

    private AppUser findUser(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private RoleDefinition resolveRole(Role role) {
        return roles.findByName(role)
                .orElseGet(() -> roles.save(new RoleDefinition(role)));
    }
}
