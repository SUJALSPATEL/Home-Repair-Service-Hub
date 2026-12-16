package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.service.RepairRequestService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/listings")
public class RepairRequestController {

    private final RepairRequestService repairRequestService;

    public RepairRequestController(RepairRequestService repairRequestService) {
        this.repairRequestService = repairRequestService;
    }

    // TODO: Add endpoints for create, findAll, findById, replace, patch, searchByTag, findByOwnerId
}
