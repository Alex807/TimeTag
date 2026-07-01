package com.alexburada.TimeTag.business.mapper;

import com.alexburada.TimeTag.business.dto.AddressDto;
import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;
import com.alexburada.TimeTag.business.dto.BusinessUpdateRequest;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.entity.Coordinates;
import org.springframework.stereotype.Component;

@Component
public class BusinessMapper {

    public Business toEntity(BusinessRegistrationRequest request, String ownerEmail) {
        Address address = Address.builder()
                .streetName(request.physicalAddress().streetName())
                .streetNumber(request.physicalAddress().streetNumber())
                .city(request.physicalAddress().city())
                .zipCode(request.physicalAddress().zipCode())
                .district(request.physicalAddress().district())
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

        Address address = Address.builder()
                .streetName(request.physicalAddress().streetName())
                .streetNumber(request.physicalAddress().streetNumber())
                .city(request.physicalAddress().city())
                .zipCode(request.physicalAddress().zipCode())
                .district(request.physicalAddress().district())
                .build();
        business.setPhysicalAddress(address);
    }

    public AddressDto toAddressDto(Address address) {
        return new AddressDto(
                address.getStreetName(),
                address.getStreetNumber(),
                address.getCity(),
                address.getZipCode(),
                address.getDistrict()
        );
    }

    public BusinessSummaryResponse toSummary(Business business) {
        Coordinates coordinates = business.getCoordinates();
        return new BusinessSummaryResponse(
                business.getId(),
                business.getBusinessName(),
                business.getBusinessLogo(),
                business.getBusinessCategory(),
                toAddressDto(business.getPhysicalAddress()),
                coordinates != null ? coordinates.getLatitude() : null,
                coordinates != null ? coordinates.getLongitude() : null
        );
    }

    public BusinessResponse toResponse(Business business) {
        AddressDto addressDto = toAddressDto(business.getPhysicalAddress());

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
                business.getCreatedAt()
        );
    }
}
