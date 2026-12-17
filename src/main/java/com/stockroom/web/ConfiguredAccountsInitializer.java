package com.stockroom.web;

import com.stockroom.dto.Dtos.CreateUserRequest;
import com.stockroom.model.Role;
import com.stockroom.service.UserAdminService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class ConfiguredAccountsInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(ConfiguredAccountsInitializer.class);

    private final UserAdminService userAdminService;
    private final Validator validator;
    private final AccountSettings admin;
    private final AccountSettings superAdmin;

    public ConfiguredAccountsInitializer(
            UserAdminService userAdminService,
            Validator validator,
            @Value("${app.bootstrap.admin.name:}") String adminName,
            @Value("${app.bootstrap.admin.email:}") String adminEmail,
            @Value("${app.bootstrap.admin.password:}") String adminPassword,
            @Value("${app.bootstrap.super-admin.name:}") String superAdminName,
            @Value("${app.bootstrap.super-admin.email:}") String superAdminEmail,
            @Value("${app.bootstrap.super-admin.password:}") String superAdminPassword) {
        this.userAdminService = userAdminService;
        this.validator = validator;
        this.admin = new AccountSettings(adminName, adminEmail, adminPassword, Role.ADMIN);
        this.superAdmin = new AccountSettings(superAdminName, superAdminEmail, superAdminPassword, Role.SUPER_ADMIN);
    }

    @Override
    public void run(String... args) {
        provision(admin);
        provision(superAdmin);
    }

    private void provision(AccountSettings settings) {
        boolean anyValueSet = hasValue(settings.name()) || hasValue(settings.email()) || hasValue(settings.password());
        if (!anyValueSet) {
            return;
        }

        if (!hasValue(settings.name()) || !hasValue(settings.email()) || !hasValue(settings.password())) {
            throw new IllegalStateException("Set all environment values for the configured " + settings.role()
                    + " account, or leave all of them empty.");
        }

        CreateUserRequest request = new CreateUserRequest(
                settings.name().trim(),
                settings.email().trim(),
                settings.password(),
                settings.role());
        Set<ConstraintViolation<CreateUserRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .sorted()
                    .findFirst()
                    .orElse("Invalid account settings");
            throw new IllegalStateException("Invalid configured " + settings.role() + " account: " + message);
        }

        userAdminService.synchronizeConfiguredUser(request);
        logger.info("Synchronized configured {} account from the environment.", settings.role());
    }

    private boolean hasValue(String value) {
        return value != null && !value.isBlank();
    }

    private record AccountSettings(String name, String email, String password, Role role) {}
}
