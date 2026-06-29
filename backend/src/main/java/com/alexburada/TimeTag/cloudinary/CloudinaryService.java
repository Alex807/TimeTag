package com.alexburada.TimeTag.cloudinary;

import org.springframework.web.multipart.MultipartFile;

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
     * Clears the CONTENTS of the app's Cloudinary upload folders ({@code timetag/logos} and
     * {@code timetag/gallery}), keeping the folders themselves. Best-effort: implementations log and
     * swallow failures, so the admin system-data wipe is never blocked by a Cloudinary outage.
     */
    void deleteAllUploads();
}

