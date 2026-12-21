package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;

@Service
public class RepairRequestService {

    private final RepairRequestRepository repairRequestRepository;
    private final CustomerProfileRepository customerProfileRepository;

    public RepairRequestService(
            RepairRequestRepository repairRequestRepository,
            CustomerProfileRepository customerProfileRepository) {
        this.repairRequestRepository = repairRequestRepository;
        this.customerProfileRepository = customerProfileRepository;
    }

    @Transactional
    public RepairRequestResponse create(RepairRequestCreateRequest request) {
        CustomerProfile owner = getOwner(request.customerId());

        RepairRequest repairRequest = new RepairRequest(
                request.title().trim(),
                request.description().trim(),
                new LinkedHashSet<>(TagNormalizer.normalize(request.tags())),
                owner);

        return toResponse(repairRequestRepository.save(repairRequest));
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findAll() {
        return repairRequestRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RepairRequestResponse findById(Long id) {
        return toResponse(getRepairRequest(id));
    }

    @Transactional
    public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
        RepairRequest repairRequest = getRepairRequest(id);
        CustomerProfile owner = getOwner(request.customerId());

        repairRequest.setTitle(request.title().trim());
        repairRequest.setDescription(request.description().trim());
        repairRequest.setTags(new LinkedHashSet<>(TagNormalizer.normalize(request.tags())));
        repairRequest.setOwner(owner);

        return toResponse(repairRequestRepository.save(repairRequest));
    }

    @Transactional
    public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
        RepairRequest repairRequest = getRepairRequest(id);

        if (request.title() != null) {
            repairRequest.setTitle(request.title().trim());
        }
        if (request.description() != null) {
            repairRequest.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            repairRequest.setTags(new LinkedHashSet<>(TagNormalizer.normalize(request.tags())));
        }
        if (request.customerId() != null) {
            repairRequest.setOwner(getOwner(request.customerId()));
        }

        return toResponse(repairRequestRepository.save(repairRequest));
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> searchByTag(String tag) {
        String normalizedTag = TagNormalizer.normalizeSingle(tag);
        if (normalizedTag.isEmpty()) {
            return List.of();
        }
        return repairRequestRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
        if (!customerProfileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Customer profile not found: " + ownerId);
        }
        return repairRequestRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private RepairRequest getRepairRequest(Long id) {
        return repairRequestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Repair request not found: " + id));
    }

    private CustomerProfile getOwner(Long ownerId) {
        return customerProfileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer profile not found: " + ownerId));
    }

    private RepairRequestResponse toResponse(RepairRequest repairRequest) {
        return new RepairRequestResponse(
                repairRequest.getId(),
                repairRequest.getTitle(),
                repairRequest.getDescription(),
                List.copyOf(repairRequest.getTags()),
                repairRequest.getOwner().getId());
    }
}
