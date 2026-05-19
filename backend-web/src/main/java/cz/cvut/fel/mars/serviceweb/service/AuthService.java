package cz.cvut.fel.mars.serviceweb.service;

import cz.cvut.fel.mars.serviceweb.controller.dto.userEntry.AuthResponse;
import cz.cvut.fel.mars.serviceweb.controller.dto.userEntry.LoginRequest;
import cz.cvut.fel.mars.serviceweb.controller.dto.userEntry.RegisterRequest;
import cz.cvut.fel.mars.serviceweb.security.AppUserPrincipal;
import cz.cvut.fel.mars.serviceweb.security.JwtService;
import cz.cvut.fel.mars.serviceweb.domain.AppUser;
import cz.cvut.fel.mars.serviceweb.repository.AppUserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.CONFLICT;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (appUserRepository.existsByUsername(request.username())) {
            throw new ResponseStatusException(CONFLICT, "Username already exists");
        }

        AppUser user = new AppUser(
                request.username(),
                passwordEncoder.encode(request.password())
        );

        AppUser savedUser = appUserRepository.save(user);

        AppUserPrincipal principal = new AppUserPrincipal(
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getPasswordHash()
        );

        String token = jwtService.generateToken(principal);

        return new AuthResponse(
                savedUser.getId(),
                savedUser.getUsername(),
                token
        );
    }

    public AuthResponse login(LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(),
                        request.password()
                )
        );

        AppUserPrincipal principal = (AppUserPrincipal) authentication.getPrincipal();

        String token = jwtService.generateToken(principal);

        return new AuthResponse(
                principal.getId(),
                principal.getUsername(),
                token
        );
    }
}
