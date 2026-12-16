package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import org.springframework.stereotype.Service;

@Service
public class CustomerProfileService {

    private final CustomerProfileRepository customerProfileRepository;

    public CustomerProfileService(CustomerProfileRepository customerProfileRepository) {
        this.customerProfileRepository = customerProfileRepository;
    }

    // TODO: Implement create, findAll, findById, replace, patch, searchByTag
}
