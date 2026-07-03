package com.alexburada.TimeTag.business;

import com.alexburada.TimeTag.business.dto.AddressDto;
import com.alexburada.TimeTag.business.dto.BusinessRegistrationRequest;
import com.alexburada.TimeTag.business.dto.BusinessResponse;
import com.alexburada.TimeTag.business.dto.BusinessSummaryResponse;
import com.alexburada.TimeTag.business.dto.BusinessUpdateRequest;
import com.alexburada.TimeTag.business.entity.Address;
import com.alexburada.TimeTag.business.entity.Business;
import com.alexburada.TimeTag.business.enums.BusinessCategory;
import com.alexburada.TimeTag.business.mapper.BusinessMapper;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for the gallery handling added to {@link BusinessMapper}. The mapper has no dependencies,
 * so it is tested directly (no mocks) — the focus is that gallery URLs survive the DTO ↔ entity round
 * trip in order, that a null gallery becomes an empty list, and that an update fully replaces the gallery.
 */
class BusinessMapperTest {

    private final BusinessMapper mapper = new BusinessMapper();

    private static final AddressDto ADDRESS =
            new AddressDto("Strada Memorandumului", 10, "Cluj-Napoca", "400114", "Cluj");

    private BusinessRegistrationRequest registrationWithGallery(List<String> gallery) {
        return new BusinessRegistrationRequest(
                "Acme Salon", null, BusinessCategory.BEAUTY, "logo.png", gallery, null,
                "contact@acme.com", "0700000000", ADDRESS);
    }

    @Test
    void toEntity_copiesGalleryImagesInOrder() {
        Business entity = mapper.toEntity(
                registrationWithGallery(List.of("a.jpg", "b.jpg", "c.jpg")), "owner@example.com");

        assertThat(entity.getGalleryImages()).containsExactly("a.jpg", "b.jpg", "c.jpg");
    }

    @Test
    void toEntity_nullGallery_becomesEmptyList() {
        Business entity = mapper.toEntity(registrationWithGallery(null), "owner@example.com");

        assertThat(entity.getGalleryImages()).isNotNull().isEmpty();
    }

    @Test
    void toEntity_doesNotShareTheRequestListReference() {
        // Defensive copy: mutating the entity's gallery must not leak back into the request's list.
        List<String> gallery = new ArrayList<>(List.of("a.jpg"));
        Business entity = mapper.toEntity(registrationWithGallery(gallery), "owner@example.com");

        entity.getGalleryImages().add("b.jpg");

        assertThat(gallery).containsExactly("a.jpg");
    }

    @Test
    void toSummaryAndToResponse_exposeGallery() {
        Business business = businessWithGallery(new ArrayList<>(List.of("a.jpg", "b.jpg")));

        BusinessSummaryResponse summary = mapper.toSummary(business);
        BusinessResponse response = mapper.toResponse(business);

        assertThat(summary.galleryImages()).containsExactly("a.jpg", "b.jpg");
        assertThat(response.galleryImages()).containsExactly("a.jpg", "b.jpg");
    }

    @Test
    void applyUpdate_replacesGalleryWithTheNewList() {
        Business business = businessWithGallery(new ArrayList<>(List.of("old1.jpg", "old2.jpg")));

        mapper.applyUpdate(updateWithGallery(List.of("new1.jpg")), business);

        assertThat(business.getGalleryImages()).containsExactly("new1.jpg");
    }

    @Test
    void applyUpdate_nullGallery_clearsIt() {
        Business business = businessWithGallery(new ArrayList<>(List.of("old1.jpg")));

        mapper.applyUpdate(updateWithGallery(null), business);

        assertThat(business.getGalleryImages()).isEmpty();
    }

    private Business businessWithGallery(List<String> gallery) {
        return Business.builder()
                .businessName("Acme Salon")
                .businessCategory(BusinessCategory.BEAUTY)
                .businessLogo("logo.png")
                .galleryImages(gallery)
                .primaryEmail("contact@acme.com")
                .primaryPhoneNumber("0700000000")
                .ownerEmail("owner@example.com")
                .physicalAddress(Address.builder()
                        .streetName("Strada Memorandumului").streetNumber(10)
                        .city("Cluj-Napoca").zipCode("400114").district("Cluj").build())
                .build();
    }

    private BusinessUpdateRequest updateWithGallery(List<String> gallery) {
        return new BusinessUpdateRequest(
                "Acme Salon", null, BusinessCategory.BEAUTY, "logo.png", gallery, null,
                "contact@acme.com", "0700000000", ADDRESS);
    }
}
