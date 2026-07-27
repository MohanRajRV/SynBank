package com.mohan.synbank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

// Incoming body for POST /accounts
public record CreateAccountRequest(

        @NotBlank(message = "ownerName is required")
        String ownerName,

        @NotBlank(message = "accountType is required")
        @Pattern(regexp = "SAVINGS|CHECKING|BUSINESS",
                 message = "accountType must be SAVINGS, CHECKING, or BUSINESS")
        String accountType
) {}
