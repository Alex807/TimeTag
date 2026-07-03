package com.alexburada.TimeTag.cloudinary;

import java.util.List;

/**
 * Response of POST /api/v1/upload/gallery: the public Cloudinary CDN URLs of the uploaded gallery
 * images, in the same order they were sent.
 */
public record UploadGalleryResponse(List<String> urls) {}
