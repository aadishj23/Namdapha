package com.example.namdapha_backend.Service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;

class EmailServiceTests {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final EmailService emailService =
            new EmailService(builder, "re_test", "Namdapha <noreply@example.com>", "admin@example.com");

    @Test
    void sendsOtpThroughResend() {
        server.expect(requestTo("https://api.resend.com/emails"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer re_test"))
                .andExpect(jsonPath("$.from").value("Namdapha <noreply@example.com>"))
                .andExpect(jsonPath("$.to[0]").value("admin@example.com"))
                .andExpect(jsonPath("$.text").value("Your OTP is: 123456\nIt expires in 10 minutes."))
                .andRespond(withSuccess("{\"id\":\"1\"}", APPLICATION_JSON));

        emailService.sendOTP("123456");

        server.verify();
    }

    @Test
    void hidesResendErrorDetails() {
        server.expect(requestTo("https://api.resend.com/emails"))
                .andRespond(withStatus(HttpStatus.FORBIDDEN).body("{\"message\":\"details\"}").contentType(APPLICATION_JSON));

        RuntimeException e = assertThrows(RuntimeException.class, () -> emailService.sendOTP("123456"));
        assertEquals("Failed to send OTP email", e.getMessage());
    }
}
