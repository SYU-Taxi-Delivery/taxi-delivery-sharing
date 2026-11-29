package com.school.party.domain.community.security;

import com.school.party.domain.community.api.*;
import com.school.party.domain.user.enums.UserStatus;
import com.school.party.domain.user.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.util.Objects;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public class CurrentUser {
    private final Clock clock;
    private final UserRepository users;
    private final CredentialFingerprint fingerprint;
    public CurrentUser(Clock clock, UserRepository users, CredentialFingerprint fingerprint) {
        this.clock = clock; this.users = users; this.fingerprint = fingerprint;
    }
    public long id(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || !(authentication.getPrincipal() instanceof CampusPrincipal p) || p.userId() <= 0)
            throw new ApiException(ErrorCode.AUTHENTICATION_REQUIRED, clock.instant());
        var user = users.findById(p.userId()).orElseThrow(() -> new ApiException(ErrorCode.AUTHENTICATION_REQUIRED, clock.instant()));
        if (user.getStatus() != UserStatus.ACTIVE) throw new ApiException(ErrorCode.AUTHENTICATION_REQUIRED, clock.instant());
        rejectIfPasswordChanged(p.userId());
        return p.userId();
    }

    /**
     * A session opened by password login carries the password fingerprint taken at login. After a
     * password reset it no longer matches: the session is invalidated and the request answers 401,
     * which the frontend already handles by sending the user to the login screen.
     */
    private void rejectIfPasswordChanged(long userId) {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) return;
        HttpSession session = attributes.getRequest().getSession(false);
        Object atLogin = session == null ? null : session.getAttribute(CredentialFingerprint.SESSION_ATTRIBUTE);
        if (atLogin == null) return; // not a password-login session (e.g. demo HTTP Basic re-checks every request)
        if (!Objects.equals(atLogin, fingerprint.of(userId))) {
            session.invalidate();
            throw new ApiException(ErrorCode.AUTHENTICATION_REQUIRED, clock.instant());
        }
    }
}
