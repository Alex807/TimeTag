package com.alexburada.TimeTag.business.mapper;

import com.alexburada.TimeTag.business.dto.AddressDto;
import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import org.springframework.stereotype.Component;

@Component
public class BusinessMapper {

    public Business toEntity(BusinessRegistrationRequest request) {
        Address address = Address.builder()
                .streetName(request.physicalAddress().streetName())
                .streetNumber(request.physicalAddress().streetNumber())
                .city(request.physicalAddress().city())
                .zipCode(request.physicalAddress().zipCode())
                .country(request.physicalAddress().country())
                .build();

        return Business.builder()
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
