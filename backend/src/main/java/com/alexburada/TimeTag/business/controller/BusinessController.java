package com.alexburada.TimeTag.business.controller;

import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.service.BusinessService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/business")
@AllArgsConstructor
public class BusinessController {

    private BusinessService businessService;

    /**
     * POST /api/v1/business
     * Register a new business.
     *
     * @param request validated registration payload
     * @return 201 Created with the persisted business representation
     */
    @PostMapping
    public ResponseEntity<BusinessResponse> registerBusiness(
            @Valid @RequestBody BusinessRegistrationRequest request
    ) {
        BusinessResponse response = businessService.registerBusiness(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
