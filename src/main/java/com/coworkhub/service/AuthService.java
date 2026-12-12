package com.coworkhub.service;

import com.coworkhub.domain.UserAccount;
import com.coworkhub.dto.AuthDtos;
import com.coworkhub.exception.UnauthorizedException;
import com.coworkhub.repository.UserAccountRepository;
import com.coworkhub.security.CurrentUser;
import com.coworkhub.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository userAccountRepository;
    private final JwtService jwtService;
    private final CurrentUser currentUser;

    public AuthService(AuthenticationManager authenticationManager,
                       UserAccountRepository userAccountRepository,
                       JwtService jwtService,
                       CurrentUser currentUser) {
        this.authenticationManager = authenticationManager;
        this.userAccountRepository = userAccountRepository;
        this.jwtService = jwtService;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (AuthenticationException ex) {
            throw new UnauthorizedException("Usuario o contraseña incorrectos");
        }
        UserAccount account = userAccountRepository.findByUsername(request.username())
                .orElseThrow(() -> new UnauthorizedException("Usuario o contraseña incorrectos"));
        String token = jwtService.generateToken(account);
        Long memberId = account.getMember() == null ? null : account.getMember().getId();
        return new AuthDtos.LoginResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                account.getUsername(),
                account.getRole().name(),
                memberId);
    }

    @Transactional(readOnly = true)
    public AuthDtos.MeResponse me() {
        UserAccount account = currentUser.account();
        Long memberId = account.getMember() == null ? null : account.getMember().getId();
        String memberName = account.getMember() == null ? null : account.getMember().getFullName();
        return new AuthDtos.MeResponse(
                account.getId(),
                account.getUsername(),
                account.getRole().name(),
                memberId,
                memberName);
    }
}
