package io.github.enzogomes2006.nexuscloud.controller;

import io.github.enzogomes2006.nexuscloud.dto.RegisterRequest;
import io.github.enzogomes2006.nexuscloud.dto.RegisterResponse;
import io.github.enzogomes2006.nexuscloud.registration.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final RegistrationService registrationService;

    public AuthController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(201).body(registrationService.register(request));
    }
}
