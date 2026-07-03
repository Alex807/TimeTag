package com.alexburada.TimeTag.cloudinary;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CloudinaryService {

    /**
     * Uploads an image file to Cloudinary under the "timetag/logos" folder.
     *
     * @param file the multipart image file (jpg, png, webp, gif)
     * @return the public HTTPS URL of the uploaded image
     */
    String uploadLogo(MultipartFile file);

    /**
     * Uploads a user profile photo to Cloudinary under the "timetag/user_profile" folder.
     *
     * @param file the multipart image file (jpg, png, webp, gif)
     * @return the public HTTPS URL of the uploaded image
     */
    String uploadProfileImage(MultipartFile file);

    /**
     * Uploads a batch of business gallery photos to Cloudinary under the "timetag/gallery" folder.
     * Each file is uploaded in turn and the resulting CDN URLs are returned in the same order, so the
     * caller can persist the gallery in the exact order the owner picked.
     *
     * @param files the multipart image files (jpg, png, webp, gif)
     * @return the public HTTPS URLs of the uploaded images, in input order
     */
    List<String> uploadGalleryImages(List<MultipartFile> files);

    /**
     * Clears the CONTENTS of the app's Cloudinary upload folders ({@code timetag/logos} and
     * {@code timetag/gallery}), keeping the folders themselves. Best-effort: implementations log and
     * swallow failures, so the admin system-data wipe is never blocked by a Cloudinary outage.
     */
    void deleteAllUploads();
}
