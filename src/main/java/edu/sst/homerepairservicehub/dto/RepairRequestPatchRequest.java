package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RepairRequestPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "Request title must not be blank")
        @Size(max = 150, message = "Request title must be at most 150 characters")
        String title,

        @Pattern(regexp = "(?s).*\\S.*", message = "Problem description must not be blank")
        @Size(max = 2000, message = "Problem description must be at most 2000 characters")
        String description,

        @Size(min = 1, message = "At least one repair category tag is required when tags are provided")
        List<@NotBlank(message = "Category tag must not be blank")
             @Size(max = 100, message = "Category tag must be at most 100 characters") String> tags,

        @Positive(message = "Customer ID must be positive")
        Long customerId
) {
}
