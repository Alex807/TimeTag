package com.alexburada.TimeTag.business.mapper;

import com.alexburada.TimeTag.business.dto.AddressDto;
import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.dto.BusinessUpdateRequest;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import org.springframework.stereotype.Component;

@Component
public class BusinessMapper {

    public Business toEntity(BusinessRegistrationRequest request, String ownerEmail) {
        Address address = Address.builder()
                .streetName(request.physicalAddress().streetName())
                .streetNumber(request.physicalAddress().streetNumber())
                .city(request.physicalAddress().city())
                .zipCode(request.physicalAddress().zipCode())
                .country(request.physicalAddress().country())
                .build();

        return Business.builder()
                .ownerEmail(ownerEmail)
                .businessName(request.businessName())
                .legalName(request.legalName())
                .businessCategory(request.businessCategory())
                .businessLogo(request.businessLogo())
                .websiteUrl(request.websiteUrl())
                .primaryEmail(request.primaryEmail())
                .primaryPhoneNumber(request.primaryPhoneNumber())
                .physicalAddress(address)
                .taxVatId(request.taxVatId())
                .currency(request.currency())
                .build();
    }

    public void applyUpdate(BusinessUpdateRequest request, Business business) {
        business.setBusinessName(request.businessName());
        business.setLegalName(request.legalName());
        business.setBusinessCategory(request.businessCategory());
        business.setBusinessLogo(request.businessLogo());
        business.setWebsiteUrl(request.websiteUrl());
        business.setPrimaryEmail(request.primaryEmail());
        business.setPrimaryPhoneNumber(request.primaryPhoneNumber());
        business.setTaxVatId(request.taxVatId());
        business.setCurrency(request.currency());

        Address address = Address.builder()
                .streetName(request.physicalAddress().streetName())
                .streetNumber(request.physicalAddress().streetNumber())
                .city(request.physicalAddress().city())
                .zipCode(request.physicalAddress().zipCode())
                .country(request.physicalAddress().country())
                .build();
        business.setPhysicalAddress(address);
    }

    public BusinessResponse toResponse(Business business) {
        AddressDto addressDto = new AddressDto(
                business.getPhysicalAddress().getStreetName(),
                business.getPhysicalAddress().getStreetNumber(),
                business.getPhysicalAddress().getCity(),
                business.getPhysicalAddress().getZipCode(),
                business.getPhysicalAddress().getCountry()
        );

        return new BusinessResponse(
                business.getId(),
                business.getOwnerEmail(),
                business.getBusinessName(),
                business.getLegalName(),
                business.getBusinessCategory(),
                business.getBusinessLogo(),
                business.getWebsiteUrl(),
                business.getPrimaryEmail(),
                business.getPrimaryPhoneNumber(),
                addressDto,
                business.getTaxVatId(),
                business.getCurrency(),
                business.getCreatedAt()
        );
    }
}
