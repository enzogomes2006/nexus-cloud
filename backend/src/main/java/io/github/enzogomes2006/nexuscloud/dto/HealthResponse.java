package io.github.enzogomes2006.nexuscloud.dto;

public record HealthResponse(
    String application,
    String status,
    String version
) {}