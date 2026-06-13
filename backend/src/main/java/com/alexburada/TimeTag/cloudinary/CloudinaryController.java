package com.alexburada.TimeTag.cloudinary;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/upload")
@RequiredArgsConstructor
public class CloudinaryController {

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
}

