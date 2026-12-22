package edu.sst.peertutoringexchange.service;

import edu.sst.peertutoringexchange.dto.*;
import edu.sst.peertutoringexchange.entity.TutorProfile;
import edu.sst.peertutoringexchange.entity.TutoringOffer;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import java.util.HashSet;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
        TutoringOffer offer = new TutoringOffer();
        offer.setOwner(getOwner(request.tutorId()));
        offer.setTitle(request.title());
        offer.setDescription(request.description());
        offer.setTags(new HashSet<>(request.tags()));
        return toResponse(repository.save(offer));
    }

    public List<TutoringOfferResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    public TutoringOfferResponse findById(Long id) {
        return toResponse(getOffer(id));
    }

    public TutoringOfferResponse replace(Long id, TutoringOfferReplaceRequest request) {
        TutoringOffer offer = getOffer(id);
        offer.setOwner(getOwner(request.tutorId()));
        offer.setTitle(request.title());
        offer.setDescription(request.description());
        offer.setTags(new HashSet<>(request.tags()));
        return toResponse(repository.save(offer));
    }

    public TutoringOfferResponse patch(Long id, TutoringOfferPatchRequest request) {
        TutoringOffer offer = getOffer(id);
        if (request.tutorId() != null) {
            offer.setOwner(getOwner(request.tutorId()));
        }
        if (request.title() != null) {
            offer.setTitle(request.title());
        }
        if (request.description() != null) {
            offer.setDescription(request.description());
        }
        if (request.tags() != null) {
            offer.setTags(new HashSet<>(request.tags()));
        }
        return toResponse(repository.save(offer));
    }

    public List<TutoringOfferResponse> searchByTag(String tag) {
        return repository.findDistinctByTag(tag).stream().map(this::toResponse).toList();
    }

    public List<TutoringOfferResponse> findByOwnerId(Long ownerId) {
        getOwner(ownerId);
        return repository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
    }

    private TutoringOffer getOffer(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing not found"));
    }

    private TutorProfile getOwner(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
    }

    private TutoringOfferResponse toResponse(TutoringOffer offer) {
        return new TutoringOfferResponse(offer.getId(), offer.getTitle(), offer.getDescription(),
                new HashSet<>(offer.getTags()), offer.getOwner().getId());
    }
}
