package com.example.namdapha_backend.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class) ;

    private final RestClient resend ;
    private final String from ;
    private final String adminEmail ;

    public EmailService(RestClient.Builder restClientBuilder,
                        @Value("${resend.api-key}") String apiKey,
                        @Value("${resend.from}") String from,
                        @Value("${ADMIN_EMAIL}") String adminEmail){
        this.resend = restClientBuilder
                .baseUrl("https://api.resend.com")
                .defaultHeaders(headers -> headers.setBearerAuth(apiKey.trim()))
                .build() ;
        this.from = from ;
        this.adminEmail = adminEmail ;
    }

    public void sendOTP(String otp){
        Map<String, Object> email = Map.of(
                "from", from,
                "to", List.of(adminEmail),
                "subject", "Password reset OTP",
                "text", "Your OTP is: " + otp + "\nIt expires in 10 minutes.") ;
        try{
            resend.post()
                    .uri("/emails")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(email)
                    .retrieve()
                    .toBodilessEntity() ;
        }
        catch(RestClientException e){
            // The message is returned to the public endpoint, so keep Resend's details in the logs only
            log.error("Resend rejected or did not receive the OTP email", e) ;
            throw new RuntimeException("Failed to send OTP email") ;
        }
    }
}
