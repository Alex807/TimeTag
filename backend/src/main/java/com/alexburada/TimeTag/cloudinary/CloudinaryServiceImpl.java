package com.alexburada.TimeTag.cloudinary;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryServiceImpl implements CloudinaryService {

    private static final String LOGOS_FOLDER = "timetag/logos";
    private static final String GALLERY_FOLDER = "timetag/gallery";
    private static final String PROFILE_FOLDER = "timetag/user_profile";

    // The app's upload folders. A system reset clears their CONTENTS but keeps the folders.
    private static final List<String> UPLOAD_FOLDERS = List.of(LOGOS_FOLDER, GALLERY_FOLDER, PROFILE_FOLDER);

    private final Cloudinary cloudinary;

    @Override
    public String uploadLogo(MultipartFile file) {
        return upload(file, LOGOS_FOLDER);
    }

    @Override
    public String uploadProfileImage(MultipartFile file) {
        return upload(file, PROFILE_FOLDER);
    }

    @Override
    public List<String> uploadGalleryImages(List<MultipartFile> files) {
        // Upload one by one and keep the input order so the owner's chosen gallery order is preserved.
        // The batch is capped upstream (controller + DTO validation), so a simple sequential loop is fine.
        return files.stream()
                .map(file -> upload(file, GALLERY_FOLDER))
                .toList();
    }

    private String upload(MultipartFile file, String folder) {
        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", folder,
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

    @Override
    public void deleteAllUploads() {
        // Delete every resource whose public_id starts with the folder prefix — this removes the
        // folder's contents but not the folder. Best-effort: a failure here must NOT abort the data
        // wipe, so we log and continue. (delete_resources_by_prefix removes up to 1000 per call,
        // which is far beyond this project's scale.)
        for (String folder : UPLOAD_FOLDERS) {
            try {
                cloudinary.api().deleteResourcesByPrefix(folder, ObjectUtils.emptyMap());
            } catch (Exception e) {
                log.warn("Cloudinary cleanup failed for folder '{}': {}", folder, e.getMessage());
            }
        }
    }
}
