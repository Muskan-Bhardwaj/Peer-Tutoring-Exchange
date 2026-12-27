package edu.sst.peertutoringexchange.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class TutorProfilePatchRequest {

    @Size(min = 2, max = 100)
    private String name;
    private boolean namePresent;

    @Email
    @Size(min = 1, max = 254)
    private String email;
    private boolean emailPresent;

    @Size(min = 5, max = 1000)
    private String bio;
    private boolean bioPresent;

    @Size(max = 10)
    private List<@NotBlank @Size(min = 1, max = 40) String> tags;
    private boolean tagsPresent;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.namePresent = true;
        this.name = name == null ? null : name.trim();
    }

    public boolean isNamePresent() {
        return namePresent;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.emailPresent = true;
        this.email = email == null ? null : email.trim();
    }

    public boolean isEmailPresent() {
        return emailPresent;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bioPresent = true;
        this.bio = bio == null ? null : bio.trim();
    }

    public boolean isBioPresent() {
        return bioPresent;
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
}
