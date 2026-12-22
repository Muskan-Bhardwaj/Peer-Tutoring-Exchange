package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.*;
import java.util.Set;

public record TutorProfileReplaceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 1000) String bio,
        @NotEmpty Set<@NotBlank @Size(max = 50) String> tags) {
}
