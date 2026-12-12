package com.coworkhub.security;

import com.coworkhub.domain.Member;
import com.coworkhub.domain.UserAccount;
import com.coworkhub.exception.ForbiddenOperationException;
import com.coworkhub.exception.UnauthorizedException;
import com.coworkhub.repository.UserAccountRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class CurrentUser {

    private final UserAccountRepository userAccountRepository;

    public CurrentUser(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    public String username() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UnauthorizedException("Debe iniciar sesión");
        }
        return authentication.getName();
    }

    public UserAccount account() {
        return userAccountRepository.findByUsername(username())
                .orElseThrow(() -> new UnauthorizedException("La cuenta autenticada ya no existe"));
    }

    public boolean hasRole(String role) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }

    public boolean isStaff() {
        return hasRole("ADMIN") || hasRole("RECEPTIONIST");
    }

    public Long memberIdOrNull() {
        Member member = account().getMember();
        return member == null ? null : member.getId();
    }

    /**
     * MEMBER solo puede operar sobre sus propios datos; ADMIN y RECEPTIONIST sobre cualquiera.
     */
    public void requireSelfOrStaff(Long memberId) {
        if (isStaff()) {
            return;
        }
        if (memberId == null || !Objects.equals(memberIdOrNull(), memberId)) {
            throw new ForbiddenOperationException("Solo puede operar sobre sus propios datos");
        }
    }

    public void requireStaff() {
        if (!isStaff()) {
            throw new ForbiddenOperationException("Esta operación requiere rol ADMIN o RECEPTIONIST");
        }
    }
}
