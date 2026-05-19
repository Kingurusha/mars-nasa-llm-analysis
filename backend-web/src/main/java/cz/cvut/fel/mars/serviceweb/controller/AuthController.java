package cz.cvut.fel.mars.serviceweb.controller;

import cz.cvut.fel.mars.serviceweb.controller.dto.userEntry.AuthResponse;
import cz.cvut.fel.mars.serviceweb.controller.dto.userEntry.LoginRequest;
import cz.cvut.fel.mars.serviceweb.controller.dto.userEntry.RegisterRequest;
import cz.cvut.fel.mars.serviceweb.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
