package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public record TutoringOfferReplaceRequest(
        @NotBlank @Size(min = 2, max = 100) String title,
        @NotBlank @Size(min = 5, max = 1000) String description,
        @NotNull @Size(max = 10) List<@NotBlank @Size(min = 1, max = 40) String> tags,
        @NotNull @Positive Long tutorId) {

    public TutoringOfferReplaceRequest {
        title = title == null ? null : title.trim();
        description = description == null ? null : description.trim();
        if (tags != null) {
            List<String> trimmed = new ArrayList<>();
            for (String tag : tags) {
                trimmed.add(tag == null ? null : tag.trim());
            }
            tags = trimmed;
        }
    }
}
