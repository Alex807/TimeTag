package com.alexburada.TimeTag.offering.mapper;

import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.offering.dto.ServiceCreateRequest;
import com.alexburada.TimeTag.offering.dto.ServiceResponse;
import com.alexburada.TimeTag.offering.dto.ServiceUpdateRequest;
import com.alexburada.TimeTag.offering.entity.Service;
import org.springframework.stereotype.Component;

@Component
public class ServiceMapper {

    public Service toEntity(ServiceCreateRequest request, Business business) {
        return Service.builder()
                .business(business)
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .durationMinutes(request.durationMinutes())
                .category(request.category())
                .active(true)
                .build();
    }

    public void applyUpdate(ServiceUpdateRequest request, Service service) {
        service.setName(request.name());
        service.setDescription(request.description());
        service.setPrice(request.price());
        service.setDurationMinutes(request.durationMinutes());
        service.setCategory(request.category());
    }

    public ServiceResponse toResponse(Service service) {
        // getBusiness().getId() reads the foreign-key value off the lazy proxy without
        // initialising the whole Business, so this is safe even outside a transaction.
        return new ServiceResponse(
                service.getId(),
                service.getBusiness().getId(),
                service.getName(),
                service.getDescription(),
                service.getPrice(),
                service.getDurationMinutes(),
                service.getCategory(),
                service.isActive(),
                service.getCreatedAt()
        );
    }
}
