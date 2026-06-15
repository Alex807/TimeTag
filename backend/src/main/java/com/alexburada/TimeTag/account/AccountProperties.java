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
 * <p>{@code adminEmails} bootstraps ADMIN accounts: any listed email resolves to
 * ADMIN on login. The role is then stored and <b>sticky</b> — once an account is
 * ADMIN it is never demoted on a later login, even if removed from this list.
 */
@Component
@ConfigurationProperties(prefix = "timetag.account")
@Getter
@Setter
public class AccountProperties {

    private List<String> adminEmails = new ArrayList<>();
}
