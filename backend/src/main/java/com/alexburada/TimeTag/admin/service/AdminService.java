package com.alexburada.TimeTag.admin.service;

public interface AdminService {

    /**
     * Wipes ALL application data so the app can run from scratch: every table's rows (the schema,
     * columns and constraints are preserved) plus the contents of the Cloudinary upload folders.
     * Admin-only.
     *
     * @param requesterEmail the verified caller's email (taken from the Google ID token)
     * @throws com.alexburada.TimeTag.exception.AdminAccessDeniedException if the caller is not a configured admin
     */
    void deleteAllData(String requesterEmail);
}
