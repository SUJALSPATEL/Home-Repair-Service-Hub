package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CustomerProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "Customer name must not be blank")
        @Size(max = 100, message = "Customer name must be at most 100 characters")
        String name,

        @Pattern(regexp = "(?s).*\\S.*", message = "Contact email must not be blank")
        @Email(message = "Contact email must be a valid email address")
        @Size(max = 150, message = "Contact email must be at most 150 characters")
        String email,

        @Pattern(regexp = "(?s).*\\S.*", message = "Description must not be blank")
        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        @Size(min = 1, message = "At least one area tag is required when tags are provided")
        List<@NotBlank(message = "Area tag must not be blank")
             @Size(max = 100, message = "Area tag must be at most 100 characters") String> tags
) {
}
