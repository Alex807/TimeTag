package com.alexburada.TimeTag.cloudinary;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CloudinaryServiceImpl implements CloudinaryService {

    private final Cloudinary cloudinary;

    @Override
    public String uploadLogo(MultipartFile file) {
        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "timetag/logos",
                            "resource_type", "image",
                            "allowed_formats", new String[]{"jpg", "jpeg", "png", "webp", "gif"}
                    )
            );
            // "secure_url" is the https:// Cloudinary CDN URL
            return (String) result.get("secure_url");

        } catch (IOException e) {
            throw new CloudinaryUploadException("Failed to upload image to Cloudinary: " + e.getMessage());
        }
    }
}

