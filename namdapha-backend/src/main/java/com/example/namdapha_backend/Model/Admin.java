package com.example.namdapha_backend.Model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "admins")
@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Admin {
    @Id
    private String id ;

    private String email ;

    private String password ;

    private String otp ;

    private Instant otpExpiresAt ;

    private int otpAttempts ;

    private Instant otpSentAt ;

    private Instant otpWindowStart ;

    private int otpSendCount ;
}
