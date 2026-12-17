package com.stockroom.api;

import com.stockroom.dto.Dtos.CreateUserRequest;
import com.stockroom.dto.Dtos.RoleUpdateRequest;
import com.stockroom.dto.Dtos.UpdateUserRequest;
import com.stockroom.dto.Dtos.UserView;
import com.stockroom.model.Role;
import com.stockroom.service.AuthService;
import com.stockroom.service.UserAdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for super-admin user management.
 */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class UserAdminController {

    private final UserAdminService userAdminService;
    private final AuthService authService;

    public UserAdminController(UserAdminService userAdminService, AuthService authService) {
        this.userAdminService = userAdminService;
        this.authService = authService;
    }

    @GetMapping
    public List<UserView> listUsers() {
        return userAdminService.listUsers();
    }

    @GetMapping("/{id}")
    public UserView getUser(@PathVariable Long id) {
        return userAdminService.getUser(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView createUser(@Valid @RequestBody CreateUserRequest request) {
        return userAdminService.createUser(request);
    }

    @PutMapping("/{id}")
    public UserView updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request) {
        return userAdminService.updateUser(id, request);
    }

    @PatchMapping("/{id}/role")
    public UserView updateUserRole(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody RoleUpdateRequest request) {
        Long actorUserId = authService.resolveUserId(authentication.getName());
        Role role = request.role();
        return userAdminService.updateUserRole(id, role, actorUserId);
    }
}
