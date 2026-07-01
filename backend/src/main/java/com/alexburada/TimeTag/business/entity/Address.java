package com.alexburada.TimeTag.business.entity;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.*;

@Embeddable //reusable part of data to prevent creating a separate table for storing this info
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Address {

    @NotBlank
    private String streetName;

    @Positive
    @Max(value = 500)
    private int streetNumber;

    @NotBlank
    @Size(max = 30)
    private String city;

    @Size(min = 4, max = 10)
    private String zipCode;

    @NotBlank
    @Size(max = 30)
    private String district;
}
