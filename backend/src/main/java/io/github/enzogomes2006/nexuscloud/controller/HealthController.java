package io.github.enzogomes2006.nexuscloud.controller;

import io.github.enzogomes2006.nexuscloud.dto.HealthResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public HealthResponse health() {

        return new HealthResponse(
            "Nexus Cloud",
            "UP",
            "0.0.1-SNAPSHOT"
        );
    }
}