package com.alexburada.TimeTag.account.enums;

/**
 * Account roles, in descending order of access. The hierarchy is documented
 * here as the foundation; full enforcement of "who can do/see what" is future
 * work (in line with the project's deferred-auth approach).
 *
 * <ul>
 *   <li>{@code ADMIN}    — global superuser: can see and change everything across the app and all businesses.</li>
 *   <li>{@code OWNER}    — full access to their own business and everything related to it.</li>
 *   <li>{@code EMPLOYEE} — access to their own work (scope to be implemented later).</li>
 *   <li>{@code CLIENT}   — can see their own appointments (and book/browse).</li>
 * </ul>
 *
 * Owners and admins are exempt from phone verification; clients and employees must verify.
 */
public enum UserRole {
    ADMIN,
    OWNER,
    EMPLOYEE,
    CLIENT
}
