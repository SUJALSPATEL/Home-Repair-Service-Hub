package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RepairRequestReplaceRequest(
        @NotBlank(message = "Request title is required")
        @Size(max = 150, message = "Request title must be at most 150 characters")
        String title,

        @NotBlank(message = "Problem description is required")
        @Size(max = 2000, message = "Problem description must be at most 2000 characters")
        String description,

        @NotEmpty(message = "At least one repair category tag is required")
        List<@NotBlank(message = "Category tag must not be blank")
             @Size(max = 100, message = "Category tag must be at most 100 characters") String> tags,

        @NotNull(message = "Customer ID is required")
        @Positive(message = "Customer ID must be positive")
        Long customerId
) {
}
