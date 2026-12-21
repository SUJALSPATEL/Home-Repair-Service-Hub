package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

@Service
public class CustomerProfileService {

    private final CustomerProfileRepository customerProfileRepository;

    public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, null);

        CustomerProfile profile = new CustomerProfile(
                request.name().trim(),
                email,
                request.description().trim(),
                new LinkedHashSet<>(TagNormalizer.normalize(request.tags())));

        return toResponse(customerProfileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> findAll() {
        return customerProfileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerProfileResponse findById(Long id) {
        return toResponse(getProfile(id));
    }

    @Transactional
    public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
        CustomerProfile profile = getProfile(id);
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, profile.getId());

        profile.setName(request.name().trim());
        profile.setEmail(email);
        profile.setDescription(request.description().trim());
        profile.setTags(new LinkedHashSet<>(TagNormalizer.normalize(request.tags())));

        return toResponse(customerProfileRepository.save(profile));
    }

    @Transactional
    public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
        CustomerProfile profile = getProfile(id);

        if (request.name() != null) {
            profile.setName(request.name().trim());
        }
        if (request.email() != null) {
            String email = normalizeEmail(request.email());
            ensureEmailAvailable(email, profile.getId());
            profile.setEmail(email);
        }
        if (request.description() != null) {
            profile.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            profile.setTags(new LinkedHashSet<>(TagNormalizer.normalize(request.tags())));
        }

        return toResponse(customerProfileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<CustomerProfileResponse> searchByTag(String tag) {
        String normalizedTag = TagNormalizer.normalizeSingle(tag);
        if (normalizedTag.isEmpty()) {
            return List.of();
        }
        return customerProfileRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    private CustomerProfile getProfile(Long id) {
        return customerProfileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer profile not found: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentProfileId) {
        customerProfileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT, "Contact email is already in use: " + email);
                });
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private CustomerProfileResponse toResponse(CustomerProfile profile) {
        return new CustomerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getDescription(),
                List.copyOf(profile.getTags()));
    }
}
