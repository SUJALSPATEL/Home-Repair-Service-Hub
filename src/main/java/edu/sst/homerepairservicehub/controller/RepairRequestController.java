package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.service.RepairRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/listings")
public class RepairRequestController {

    private final RepairRequestService repairRequestService;

    public RepairRequestController(RepairRequestService repairRequestService) {
        this.repairRequestService = repairRequestService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RepairRequestResponse create(@Valid @RequestBody RepairRequestCreateRequest request) {
        return repairRequestService.create(request);
    }

    @GetMapping
    public List<RepairRequestResponse> findAll() {
        return repairRequestService.findAll();
    }

    @GetMapping("/{id}")
    public RepairRequestResponse findById(@PathVariable Long id) {
        return repairRequestService.findById(id);
    }

    @PutMapping("/{id}")
    public RepairRequestResponse replace(
            @PathVariable Long id,
            @Valid @RequestBody RepairRequestReplaceRequest request) {
        return repairRequestService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public RepairRequestResponse patch(
            @PathVariable Long id,
            @Valid @RequestBody RepairRequestPatchRequest request) {
        return repairRequestService.patch(id, request);
    }

    @GetMapping("/search")
    public List<RepairRequestResponse> searchByTag(@RequestParam String tag) {
        return repairRequestService.searchByTag(tag);
    }

    @GetMapping("/by-owner/{ownerId}")
    public List<RepairRequestResponse> findByOwnerId(@PathVariable Long ownerId) {
        return repairRequestService.findByOwnerId(ownerId);
    }
}
