package com.alexburada.TimeTag.account;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Account configuration bound from {@code timetag.account}.
 *
 * <p>{@code adminEmails} is the single source of truth for ADMIN: any listed email
 * resolves to ADMIN on login, and an account removed from this list is demoted to its
 * data-derived role on its next login (no sticky admin).
 */
@Component
@ConfigurationProperties(prefix = "timetag.account")
@Getter
@Setter
public class AccountProperties {

    private List<String> adminEmails = new ArrayList<>();
}
