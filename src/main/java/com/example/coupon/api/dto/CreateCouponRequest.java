package com.example.coupon.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCouponRequest(
    @Schema(example = "WIOSNA", description = "Unique coupon code (case-insensitive)")
        @NotBlank
        @Size(max = 64)
        String code,
    @Schema(example = "PL", description = "ISO 3166-1 alpha-2 country code the coupon is valid in")
        @NotBlank
        @Pattern(regexp = "[A-Za-z]{2}", message = "must be a 2-letter ISO country code")
        String country,
    @Schema(example = "100", description = "Maximum number of times the coupon may be used")
        @Min(value = 1, message = "must be at least 1")
        int maxUses) {}
