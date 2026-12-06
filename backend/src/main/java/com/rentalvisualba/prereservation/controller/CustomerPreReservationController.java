package com.rentalvisualba.prereservation.controller;

import com.rentalvisualba.customeruser.dto.CustomerProfile;
import com.rentalvisualba.prereservation.dto.CustomerPreReservationRequest;
import com.rentalvisualba.prereservation.dto.PreReservationResponse;
import com.rentalvisualba.prereservation.service.PreReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/pre-reservations")
public class CustomerPreReservationController {
    private final PreReservationService service;

    public CustomerPreReservationController(PreReservationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PreReservationResponse create(
        Authentication authentication,
        @Valid @RequestBody CustomerPreReservationRequest request
    ) {
        CustomerProfile customer = (CustomerProfile) authentication.getPrincipal();
        return service.createForCustomer(customer.clientId(), request);
    }
}
