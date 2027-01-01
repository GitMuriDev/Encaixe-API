package com.encaixe.user;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AppUserService appUserService;
    private final AuthService authService;
    private final TokenService tokenService;

    public AuthController(AppUserService appUserService, AuthService authService, TokenService tokenService) {
        this.appUserService = appUserService;
        this.authService = authService;
        this.tokenService = tokenService;
    }

    @PostMapping("/register")
    public ResponseEntity<AppUserResponse> register(@Valid @RequestBody RegisterOwnerRequest request) {
        AppUserResponse response = appUserService.registerOwner(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        AppUser user = authService.authenticate(request);
        String token = tokenService.generate(user);
        return ResponseEntity.ok(new LoginResponse(token));
    }

    @PostMapping("/register/customer")
    public ResponseEntity<AppUserResponse> registerCustomer(@Valid @RequestBody CreateCustomerRequest request) {
        AppUserResponse response = appUserService.createCustomer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
