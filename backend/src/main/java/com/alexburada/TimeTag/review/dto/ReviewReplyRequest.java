package com.alexburada.TimeTag.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body for a business owner's public reply to a review. */
public record ReviewReplyRequest(

        @NotBlank(message = "Reply must not be blank")
        @Size(max = 1000, message = "Reply must not exceed 1000 characters")
        String reply
) {}
