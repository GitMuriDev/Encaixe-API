package com.encaixe.user;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class AppUserController {

    private final AppUserService appUserService;

    public AppUserController(AppUserService appUserService) {
        this.appUserService = appUserService;
    }

    // "jwt" é o token de quem está chamando, já conferido pelo SecurityConfig.
    @PostMapping("/professionals")
    public ResponseEntity<AppUserResponse> createProfessional(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateProfessionalRequest request) {

        Long companyId = jwt.getClaim("companyId");
        AppUserResponse response = appUserService.createProfessional(companyId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
