package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class TutoringOfferPatchRequest {

    @Size(min = 2, max = 100)
    private String title;
    private boolean titlePresent;

    @Size(min = 5, max = 1000)
    private String description;
    private boolean descriptionPresent;

    @Size(max = 10)
    private List<@NotBlank @Size(min = 1, max = 40) String> tags;
    private boolean tagsPresent;

    @Positive
    private Long tutorId;
    private boolean tutorIdPresent;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.titlePresent = true;
        this.title = title == null ? null : title.trim();
    }

    public boolean isTitlePresent() {
        return titlePresent;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.descriptionPresent = true;
        this.description = description == null ? null : description.trim();
    }

    public boolean isDescriptionPresent() {
        return descriptionPresent;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tagsPresent = true;
        if (tags == null) {
            this.tags = null;
        } else {
            List<String> trimmed = new ArrayList<>();
            for (String tag : tags) {
                trimmed.add(tag == null ? null : tag.trim());
            }
            this.tags = trimmed;
        }
    }

    public boolean isTagsPresent() {
        return tagsPresent;
    }

    public Long getTutorId() {
        return tutorId;
    }

    public void setTutorId(Long tutorId) {
        this.tutorIdPresent = true;
        this.tutorId = tutorId;
    }

    public boolean isTutorIdPresent() {
        return tutorIdPresent;
    }
}
