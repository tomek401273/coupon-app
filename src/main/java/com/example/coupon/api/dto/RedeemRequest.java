package com.example.coupon.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RedeemRequest(
    @Schema(example = "user-123", description = "Identifier of the user redeeming the coupon")
        @NotBlank
        @Size(max = 128)
        String userId) {}
