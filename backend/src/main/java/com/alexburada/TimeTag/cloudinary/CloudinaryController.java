package com.alexburada.TimeTag.cloudinary;

import com.alexburada.TimeTag.exception.TooManyGalleryImagesException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/upload")
@RequiredArgsConstructor
public class CloudinaryController {

    // Keep in sync with the @Size cap on BusinessRegistrationRequest/BusinessUpdateRequest.galleryImages
    // and the frontend GalleryUploader limit.
    private static final int MAX_GALLERY_IMAGES = 10;

    private final CloudinaryService cloudinaryService;

    /**
     * POST /api/v1/upload/logo
     * Accepts a multipart image file, uploads it to Cloudinary, and returns the public CDN URL.
     * The returned URL should be stored in the 'businessLogo' field when registering or updating a business.
     *
     * @param file image file (jpg, jpeg, png, webp, gif — max 15 MB)
     * @return 200 OK with { "url": "https://res.cloudinary.com/..." }
     */
    @PostMapping(value = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadResponse> uploadLogo(
            @RequestParam("file") MultipartFile file
    ) {
        String url = cloudinaryService.uploadLogo(file);
        return ResponseEntity.ok(new UploadResponse(url));
    }

    /**
     * POST /api/v1/upload/gallery
     * Accepts up to 10 multipart image files, uploads them to Cloudinary (folder timetag/gallery), and
     * returns their public CDN URLs in the same order. Those URLs are then stored in the business's
     * 'galleryImages' when registering or updating it. Uploading more than the limit is rejected before
     * any image is sent to Cloudinary, so a bad request never wastes uploads.
     *
     * @param files image files (jpg, jpeg, png, webp, gif — max 15 MB each, at most 10)
     * @return 200 OK with { "urls": ["https://res.cloudinary.com/...", ...] }
     */
    @PostMapping(value = "/gallery", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadGalleryResponse> uploadGallery(
            @RequestParam("files") List<MultipartFile> files
    ) {
        if (files.size() > MAX_GALLERY_IMAGES) {
            throw new TooManyGalleryImagesException(
                    "A business gallery can have at most " + MAX_GALLERY_IMAGES + " images.");
        }
        List<String> urls = cloudinaryService.uploadGalleryImages(files);
        return ResponseEntity.ok(new UploadGalleryResponse(urls));
    }
}
