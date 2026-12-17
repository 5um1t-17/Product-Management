package com.stockroom.api;

import com.stockroom.dto.Dtos.ProductRatingRequest;
import com.stockroom.dto.Dtos.ProductRatingSummary;
import com.stockroom.service.AuthService;
import com.stockroom.service.ProductRatingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products/{productId}/ratings")
public class ProductRatingController {

    private final ProductRatingService ratingService;
    private final AuthService authService;

    public ProductRatingController(ProductRatingService ratingService, AuthService authService) {
        this.ratingService = ratingService;
        this.authService = authService;
    }

    @GetMapping
    public ProductRatingSummary summary(
            @PathVariable Long productId, Authentication authentication) {
        return ratingService.summary(productId, currentUserId(authentication));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("isAuthenticated()")
    public ProductRatingSummary rate(
            Authentication authentication,
            @PathVariable Long productId,
            @Valid @RequestBody ProductRatingRequest request) {
        return ratingService.rate(productId, authService.resolveUserId(authentication.getName()), request.rating());
    }

    private Long currentUserId(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return authService.resolveUserId(authentication.getName());
    }
}
