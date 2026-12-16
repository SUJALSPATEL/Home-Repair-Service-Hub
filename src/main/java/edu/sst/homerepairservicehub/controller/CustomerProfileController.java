package edu.sst.homerepairservicehub.controller;

import edu.sst.homerepairservicehub.service.CustomerProfileService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class CustomerProfileController {

    private final CustomerProfileService customerProfileService;

    public CustomerProfileController(CustomerProfileService customerProfileService) {
        this.customerProfileService = customerProfileService;
    }

    // TODO: Add endpoints for create, findAll, findById, replace, patch, searchByTag
}
