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
}

