package com.alexburada.TimeTag.exception;

/**
 * Thrown when a gallery upload request carries more images than a business is allowed to have.
 * Maps to 400 Bad Request in {@link GlobalExceptionHandler}.
 */
public class TooManyGalleryImagesException extends RuntimeException {
    public TooManyGalleryImagesException(String message) {
        super(message);
    }
}
