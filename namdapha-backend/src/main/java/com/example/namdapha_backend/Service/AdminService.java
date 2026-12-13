package com.example.namdapha_backend.Service;

import com.example.namdapha_backend.Model.Admin;
import com.example.namdapha_backend.Repository.AdminRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class AdminService {

    @Autowired
    private AdminRepository adminRepository ;

    @Autowired
    private MongoTemplate mongoTemplate ;

    @Autowired
    private JwtService jwtService ;

    @Autowired
    private EmailService emailService ;

    @Value("${ADMIN_EMAIL}")
    private String adminEmail;

    private static final Duration OTP_VALIDITY = Duration.ofMinutes(10) ;
    private static final Duration OTP_COOLDOWN = Duration.ofMinutes(1) ;
    private static final Duration OTP_WINDOW = Duration.ofHours(1) ;
    private static final int MAX_OTPS_PER_WINDOW = 3 ;
    private static final int MAX_OTP_ATTEMPTS = 5 ;

    private static final Pattern BCRYPT_HASH = Pattern.compile("\\A\\$2[aby]?\\$\\d\\d\\$[./0-9A-Za-z]{53}\\z") ;

    private final SecureRandom random = new SecureRandom() ;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder() ;

    // Passwords used to be stored as plain text; hash any that remain before requests are served
    @PostConstruct
    void hashPlainTextPasswords(){
        for(Admin admin : adminRepository.findAll()){
            String password = admin.getPassword() ;
            if(password != null && !BCRYPT_HASH.matcher(password).matches()){
                admin.setPassword(passwordEncoder.encode(password));
                adminRepository.save(admin) ;
            }
        }
    }

    public Admin registerAdmin(String email,String password){
        if(!email.equals(adminEmail)){
            throw new RuntimeException("Wrong email for admin") ;
        }
        Admin admin = Admin.builder()
                .email(email)
                .password(passwordEncoder.encode(password))
                .build() ;
        return adminRepository.save(admin);
    }

    public String login(String email,String password){

        if (!email.equals(adminEmail)) {
            throw new RuntimeException("Login is allowed only for the admin account.");
        }


        Optional<Admin> adminOpt = adminRepository.findByEmail(email) ;
        if(adminOpt.isPresent()){
            Admin admin = adminOpt.get() ;
            if(passwordEncoder.matches(password, admin.getPassword())){
                System.out.println("User logged in");
                return jwtService.generateToken(email);
            }
        }
        throw new RuntimeException("Invalid Credentials");
    }

    // OTP state lives in the database and changes atomically, so the limits hold across
    // multiple instances and concurrent requests
    public void sendPasswordResetOTP() {
        Instant now = Instant.now() ;

        // Only one request per cooldown period can match this query
        Query cooldownOver = Query.query(Criteria.where("email").is(adminEmail).orOperator(
                Criteria.where("otpSentAt").is(null),
                Criteria.where("otpSentAt").lte(now.minus(OTP_COOLDOWN)))) ;
        Admin admin = mongoTemplate.findAndModify(cooldownOver, Update.update("otpSentAt", now), Admin.class) ;
        if(admin == null){
            if(adminRepository.findByEmail(adminEmail).isEmpty()){
                throw new RuntimeException("No admin account found") ;
            }
            throw new RuntimeException("An OTP was requested recently. Please wait a minute before requesting another.") ;
        }

        boolean windowActive = admin.getOtpWindowStart() != null
                && now.isBefore(admin.getOtpWindowStart().plus(OTP_WINDOW)) ;
        int alreadySent = windowActive ? admin.getOtpSendCount() : 0 ;
        if(alreadySent >= MAX_OTPS_PER_WINDOW){
            throw new RuntimeException("Too many OTP requests. Please try again in an hour.") ;
        }

        String otpCode = String.format("%08d", random.nextInt(100_000_000)) ;
        mongoTemplate.updateFirst(byAdminEmail(), new Update()
                .set("otp", otpCode)
                .set("otpExpiresAt", now.plus(OTP_VALIDITY))
                .set("otpAttempts", 0)
                .set("otpWindowStart", windowActive ? admin.getOtpWindowStart() : now)
                .set("otpSendCount", alreadySent + 1), Admin.class) ;
        emailService.sendOTP(otpCode);
    }

    public void resetPassword(String email,String otp,String newPassword){
        if (!email.equals(adminEmail)) {
            throw new RuntimeException("Password reset is allowed only for the admin email address.");
        }

        // Count the attempt before checking the code, so parallel guesses can't get past the limit
        Query attemptAllowed = byAdminEmail()
                .addCriteria(Criteria.where("otpExpiresAt").gt(Instant.now()))
                .addCriteria(Criteria.where("otpAttempts").lt(MAX_OTP_ATTEMPTS)) ;
        Admin admin = mongoTemplate.findAndModify(attemptAllowed, new Update().inc("otpAttempts", 1), Admin.class) ;
        if(admin == null){
            throw new RuntimeException("OTP has expired or had too many wrong attempts. Please request a new one.") ;
        }
        if(!otp.equals(admin.getOtp())){
            throw new RuntimeException("Invalid OTP") ;
        }

        // Matching on the OTP again makes sure it can only be used once
        Query otpUnused = byAdminEmail().addCriteria(Criteria.where("otp").is(otp)) ;
        Update changePassword = new Update()
                .set("password", passwordEncoder.encode(newPassword))
                .unset("otp")
                .unset("otpExpiresAt") ;
        if(mongoTemplate.updateFirst(otpUnused, changePassword, Admin.class).getMatchedCount() == 0){
            throw new RuntimeException("Invalid OTP") ;
        }
    }

    private Query byAdminEmail(){
        return Query.query(Criteria.where("email").is(adminEmail)) ;
    }
}
