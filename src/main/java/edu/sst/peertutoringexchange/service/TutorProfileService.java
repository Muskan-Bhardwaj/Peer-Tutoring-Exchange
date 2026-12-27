package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePageResponse;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.exception.DuplicateTutorProfileEmailException;
import edu.sst.peertutoringexchange.exception.InvalidRequestException;
import edu.sst.peertutoringexchange.exception.TutorProfileNotFoundException;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TutorProfileService {

    private final TutorProfileRepository repository;

    public TutorProfileService(TutorProfileRepository repository) {
        this.repository = repository;
    }

    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        checkEmail(request.email(), null);
        TutorProfile profile = new TutorProfile();
        profile.setName(request.name());
        profile.setEmail(request.email());
        profile.setBio(request.bio());
        profile.setTags(new HashSet<>(request.tags()));
        return toResponse(saveProfile(profile));
    }

    @Transactional(readOnly = true)
    public TutorProfilePageResponse findAll(int page, int size) {
        validatePaging(page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return toPageResponse(repository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public TutorProfileResponse findById(Long id) {
        validateId(id, "id");
        return toResponse(getProfile(id));
    }

    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        validateId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        TutorProfile profile = getProfile(id);
        checkEmail(request.email(), id);
        profile.setName(request.name());
        profile.setEmail(request.email());
        profile.setBio(request.bio());
        profile.setTags(new HashSet<>(request.tags()));
        return toResponse(saveProfile(profile));
    }

    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        validateId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        Map<String, String> errors = new LinkedHashMap<>();
        if (request.isNamePresent() && request.getName() == null) {
            errors.put("name", "must not be null");
        }
        if (request.isEmailPresent() && request.getEmail() == null) {
            errors.put("email", "must not be null");
        }
        if (request.isBioPresent() && request.getBio() == null) {
            errors.put("bio", "must not be null");
        }
        if (request.isTagsPresent() && request.getTags() == null) {
            errors.put("tags", "must not be null");
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException("Validation failed", errors);
        }

        TutorProfile profile = getProfile(id);
        if (request.isNamePresent()) {
            profile.setName(request.getName());
        }
        if (request.isEmailPresent()) {
            checkEmail(request.getEmail(), id);
            profile.setEmail(request.getEmail());
        }
        if (request.isBioPresent()) {
            profile.setBio(request.getBio());
        }
        if (request.isTagsPresent()) {
            profile.setTags(new HashSet<>(request.getTags()));
        }
        return toResponse(saveProfile(profile));
    }

    @Transactional(readOnly = true)
    public TutorProfilePageResponse searchByTag(String tag, int page, int size) {
        String trimmedTag = tag == null ? "" : tag.trim();
        if (trimmedTag.isEmpty() || trimmedTag.length() > 40) {
            throw new InvalidRequestException("Invalid tag", Map.of("tag", "must be 1 to 40 characters"));
        }
        validatePaging(page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return toPageResponse(repository.findDistinctByTag(trimmedTag, pageable));
    }

    private TutorProfile getProfile(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new TutorProfileNotFoundException("Tutor profile not found: " + id));
    }

    private void checkEmail(String email, Long currentId) {
        repository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(currentId)) {
                throw new DuplicateTutorProfileEmailException("Email already in use: " + email);
            }
        });
    }

    private TutorProfile saveProfile(TutorProfile profile) {
        try {
            return repository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateTutorProfileEmailException("Email already in use: " + profile.getEmail());
        }
    }

    private void validateId(Long id, String field) {
        if (id == null || id <= 0) {
            throw new InvalidRequestException("Invalid " + field, Map.of(field, "must be a positive integer"));
        }
    }

    private void validatePaging(int page, int size) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (page < 0) {
            errors.put("page", "must be greater than or equal to 0");
        }
        if (size < 1 || size > 100) {
            errors.put("size", "must be between 1 and 100");
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException("Invalid pagination parameters", errors);
        }
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(profile.getId(), profile.getName(), profile.getEmail(),
                profile.getBio(), new HashSet<>(profile.getTags()));
    }

    private TutorProfilePageResponse toPageResponse(Page<TutorProfile> pageResult) {
        List<TutorProfileResponse> content = pageResult.getContent().stream().map(this::toResponse).toList();
        boolean empty = pageResult.getTotalElements() == 0;
        boolean first = empty || pageResult.isFirst();
        boolean last = empty || pageResult.isLast();
        return new TutorProfilePageResponse(content, pageResult.getNumber(), pageResult.getSize(),
                pageResult.getTotalElements(), pageResult.getTotalPages(), first, last);
    }
}
