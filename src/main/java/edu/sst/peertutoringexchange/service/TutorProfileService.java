package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.*;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import java.util.HashSet;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class TutorProfileService {

    private final TutorProfileRepository repository;

    public TutorProfileService(TutorProfileRepository repository) {
        this.repository = repository;
    }

    public TutorProfileResponse create(TutorProfileCreateRequest request) {
        checkEmail(request.email(), null);
        TutorProfile profile = new TutorProfile();
        profile.setName(request.name());
        profile.setEmail(request.email());
        profile.setBio(request.bio());
        profile.setTags(new HashSet<>(request.tags()));
        return toResponse(repository.save(profile));
    }

    public List<TutorProfileResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public TutorProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    public TutorProfileResponse replace(Long id, TutorProfileReplaceRequest request) {
        TutorProfile profile = getProfile(id);
        checkEmail(request.email(), id);
        profile.setName(request.name());
        profile.setEmail(request.email());
        profile.setBio(request.bio());
        profile.setTags(new HashSet<>(request.tags()));
        return toResponse(repository.save(profile));
    }

    public TutorProfileResponse patch(Long id, TutorProfilePatchRequest request) {
        TutorProfile profile = getProfile(id);
        if (request.name() != null) {
            profile.setName(request.name());
        }
        if (request.email() != null) {
            checkEmail(request.email(), id);
            profile.setEmail(request.email());
        }
        if (request.bio() != null) {
            profile.setBio(request.bio());
        }
        if (request.tags() != null) {
            profile.setTags(new HashSet<>(request.tags()));
        }
        return toResponse(repository.save(profile));
    }

    public List<TutorProfileResponse> searchByTag(String tag) {
        return repository.findDistinctByTag(tag).stream().map(this::toResponse).toList();
    }

    private TutorProfile getProfile(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
    }

    private void checkEmail(String email, Long currentId) {
        repository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(currentId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
            }
        });
    }

    private TutorProfileResponse toResponse(TutorProfile profile) {
        return new TutorProfileResponse(profile.getId(), profile.getName(), profile.getEmail(),
                profile.getBio(), new HashSet<>(profile.getTags()));
    }
}
