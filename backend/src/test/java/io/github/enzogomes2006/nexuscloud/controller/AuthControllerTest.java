package io.github.enzogomes2006.nexuscloud.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import io.github.enzogomes2006.nexuscloud.dto.RegisterRequest;
import io.github.enzogomes2006.nexuscloud.dto.RegisterResponse;
import io.github.enzogomes2006.nexuscloud.registration.DuplicateEmailException;
import io.github.enzogomes2006.nexuscloud.registration.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(AuthController.class)
@Import(GlobalExceptionHandler.class)
class AuthControllerTest {
    @Autowired MockMvc mockMvc;
    @MockitoBean RegistrationService registrationService;

    @Test
    void returnsCreatedResponseWithoutSecrets() throws Exception {
        when(registrationService.register(any(RegisterRequest.class))).thenReturn(new RegisterResponse(
                UUID.fromString("7d8a2a2b-ec47-4b47-8eb4-fde72a53d90a"), "Reader",
                "reader@example.invalid", "USER", "ACTIVE", 5_000_000_000L, 0));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Reader\",\"email\":\"reader@example.invalid\",\"password\":\"a long password with spaces\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("reader@example.invalid"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.quotaBytes").value(5_000_000_000L))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void acceptsOuterEmailWhitespaceAndPreservesPlusTag() throws Exception {
        when(registrationService.register(any(RegisterRequest.class))).thenReturn(new RegisterResponse(
                UUID.randomUUID(), "Reader", "reader+tag@example.invalid", "USER", "ACTIVE", 5_000_000_000L, 0));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Reader\",\"email\":\" Reader+tag@EXAMPLE.invalid \",\"password\":\"123456789012345\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void rejectsInvalidFieldsAndShortPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"\",\"email\":\"invalid\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.displayName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsConflictForDuplicateEmail() throws Exception {
        when(registrationService.register(any(RegisterRequest.class))).thenThrow(new DuplicateEmailException());
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Reader\",\"email\":\"reader@example.invalid\",\"password\":\"123456789012345\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsUnknownAdminAndQuotaFieldsViaValidation() throws Exception {
        when(registrationService.register(any(RegisterRequest.class))).thenReturn(new RegisterResponse(
                UUID.randomUUID(), "Reader", "reader@example.invalid", "USER", "ACTIVE", 5_000_000_000L, 0));
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Reader\",\"email\":\"reader@example.invalid\",\"password\":\"123456789012345\",\"role\":\"ADMIN\",\"quotaBytes\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.quotaBytes").value(5_000_000_000L));
    }
    @Test
    void rejectsEmptyAndOverlongDisplayNames() throws Exception {
        assertBadRequest("{\"displayName\":\"\",\"email\":\"reader@example.invalid\","
                + "\"password\":\"123456789012345\"}");
        assertBadRequest("{\"displayName\":\"" + "x".repeat(101)
                + "\",\"email\":\"reader@example.invalid\",\"password\":\"123456789012345\"}");
    }

    @Test
    void rejectsInvalidAndNonAsciiEmails() throws Exception {
        assertBadRequest("{\"displayName\":\"Reader\",\"email\":\"not-an-email\","
                + "\"password\":\"123456789012345\"}");
        assertBadRequest("{\"displayName\":\"Reader\",\"email\":\"réader@example.invalid\","
                + "\"password\":\"123456789012345\"}");
    }

    @Test
    void rejectsEmptyShortAndOverlongPasswords() throws Exception {
        for (String password : java.util.List.of("", "12345678901234", "x".repeat(129))) {
            assertBadRequest("{\"displayName\":\"Reader\",\"email\":\"reader@example.invalid\","
                    + "\"password\":\"" + password + "\"}");
        }
    }

    @Test
    void acceptsPasswordAtMaximumLength() throws Exception {
        when(registrationService.register(any(RegisterRequest.class))).thenReturn(new RegisterResponse(
                UUID.randomUUID(), "Reader", "reader@example.invalid", "USER", "ACTIVE", 5_000_000_000L, 0));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Reader\",\"email\":\"reader@example.invalid\","
                                + "\"password\":\"" + "x".repeat(128) + "\"}"))
                .andExpect(status().isCreated());
    }

    private void assertBadRequest(String body) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

}
