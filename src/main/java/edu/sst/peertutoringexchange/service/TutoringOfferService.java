package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.TutoringOfferCreateRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferPageResponse;
import edu.sst.peertutoringexchange.dto.TutoringOfferPatchRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutoringOfferResponse;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.exception.InvalidRequestException;
import edu.sst.peertutoringexchange.exception.TutorProfileNotFoundException;
import edu.sst.peertutoringexchange.exception.TutoringOfferNotFoundException;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TutoringOfferService {

    private final TutoringOfferRepository repository;
    private final TutorProfileRepository profileRepository;

    public TutoringOfferService(TutoringOfferRepository repository, TutorProfileRepository profileRepository) {
        this.repository = repository;
        this.profileRepository = profileRepository;
    }

    public TutoringOfferResponse create(TutoringOfferCreateRequest request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        validateId(request.tutorId(), "tutorId");
        TutoringOffer offer = new TutoringOffer();
        offer.setOwner(getOwner(request.tutorId()));
        offer.setTitle(request.title());
        offer.setDescription(request.description());
        offer.setTags(new HashSet<>(request.tags()));
        return toResponse(repository.save(offer));
    }

    @Transactional(readOnly = true)
    public TutoringOfferPageResponse findAll(int page, int size) {
        validatePaging(page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return toPageResponse(repository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public TutoringOfferResponse findById(Long id) {
        validateId(id, "id");
        return toResponse(getOffer(id));
    }

    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        validateId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        validateId(request.tutorId(), "tutorId");
        TutoringOffer offer = getOffer(id);
        offer.setOwner(getOwner(request.tutorId()));
        offer.setTitle(request.title());
        offer.setDescription(request.description());
        offer.setTags(new HashSet<>(request.tags()));
        return toResponse(repository.save(offer));
    }

    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        validateId(id, "id");
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        Map<String, String> errors = new LinkedHashMap<>();
        if (request.isTitlePresent() && request.getTitle() == null) {
            errors.put("title", "must not be null");
        }
        if (request.isDescriptionPresent() && request.getDescription() == null) {
            errors.put("description", "must not be null");
        }
        if (request.isTagsPresent() && request.getTags() == null) {
            errors.put("tags", "must not be null");
        }
        if (request.isTutorIdPresent() && request.getTutorId() == null) {
            errors.put("tutorId", "must not be null");
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException("Validation failed", errors);
        }

        TutoringOffer offer = getOffer(id);
        if (request.isTutorIdPresent()) {
            validateId(request.getTutorId(), "tutorId");
            offer.setOwner(getOwner(request.getTutorId()));
        }
        if (request.isTitlePresent()) {
            offer.setTitle(request.getTitle());
        }
        if (request.isDescriptionPresent()) {
            offer.setDescription(request.getDescription());
        }
        if (request.isTagsPresent()) {
            offer.setTags(new HashSet<>(request.getTags()));
        }
        return toResponse(repository.save(offer));
    }

    @Transactional(readOnly = true)
    public TutoringOfferPageResponse searchByTag(String tag, int page, int size) {
        String trimmedTag = tag == null ? "" : tag.trim();
        if (trimmedTag.isEmpty() || trimmedTag.length() > 40) {
            throw new InvalidRequestException("Invalid tag", Map.of("tag", "must be 1 to 40 characters"));
        }
        validatePaging(page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return toPageResponse(repository.findDistinctByTag(trimmedTag, pageable));
    }

    @Transactional(readOnly = true)
    public TutoringOfferPageResponse findByOwnerId(Long ownerId, int page, int size) {
        validateId(ownerId, "ownerId");
        validatePaging(page, size);
        getOwner(ownerId);
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return toPageResponse(repository.findByOwner_Id(ownerId, pageable));
    }

    private TutoringOffer getOffer(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new TutoringOfferNotFoundException("Tutoring offer not found: " + id));
    }

    private TutorProfile getOwner(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new TutorProfileNotFoundException("Tutor profile not found: " + id));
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

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        return new TutoringOfferResponse(offer.getId(), offer.getTitle(), offer.getDescription(),
                new HashSet<>(offer.getTags()), offer.getOwner().getId());
    }

    private TutoringOfferPageResponse toPageResponse(Page<TutoringOffer> pageResult) {
        List<TutoringOfferResponse> content = pageResult.getContent().stream().map(this::toResponse).toList();
        boolean empty = pageResult.getTotalElements() == 0;
        boolean first = empty || pageResult.isFirst();
        boolean last = empty || pageResult.isLast();
        return new TutoringOfferPageResponse(content, pageResult.getNumber(), pageResult.getSize(),
                pageResult.getTotalElements(), pageResult.getTotalPages(), first, last);
    }
}
