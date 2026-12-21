package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CustomerProfileReplaceRequest(
        @NotBlank(message = "Customer name is required")
        @Size(max = 100, message = "Customer name must be at most 100 characters")
        String name,

        @NotBlank(message = "Contact email is required")
        @Email(message = "Contact email must be a valid email address")
        @Size(max = 150, message = "Contact email must be at most 150 characters")
        String email,

        @NotBlank(message = "Description is required")
        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        @NotEmpty(message = "At least one area tag is required")
        List<@NotBlank(message = "Area tag must not be blank")
             @Size(max = 100, message = "Area tag must be at most 100 characters") String> tags
) {
}
