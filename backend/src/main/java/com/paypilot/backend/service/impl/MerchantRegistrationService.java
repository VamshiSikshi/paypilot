package com.paypilot.backend.service.impl;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.user.User;
import com.paypilot.backend.domain.user.UserAuthAccount;
import com.paypilot.backend.domain.user.UserAuthAccountRepository;
import com.paypilot.backend.domain.user.UserRepository;
import com.paypilot.backend.domain.user.UserRole;
import com.paypilot.backend.domain.user.UserStatus;
import com.paypilot.backend.dto.auth.CurrentUserResponse;
import com.paypilot.backend.dto.auth.RegisterRequest;
import com.paypilot.backend.dto.auth.RegistrationResponse;
import com.paypilot.backend.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.paypilot.backend.exception.InvalidRegistrationException;
import java.nio.charset.StandardCharsets;

import java.util.Locale;

@Service
public class MerchantRegistrationService {

    private static final String COUNTRY = "IN";
    private static final String DEFAULT_CURRENCY = "INR";
    private static final String TIMEZONE = "Asia/Kolkata";

    private final MerchantRepository merchantRepository;
    private final UserRepository userRepository;
    private final UserAuthAccountRepository userAuthAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public MerchantRegistrationService(
            MerchantRepository merchantRepository,
            UserRepository userRepository,
            UserAuthAccountRepository userAuthAccountRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.merchantRepository = merchantRepository;
        this.userRepository = userRepository;
        this.userAuthAccountRepository = userAuthAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public RegistrationResponse register(RegisterRequest request) {
        String businessName = request.businessName().trim();
        String ownerName = request.ownerName().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        int passwordBytes = request.password()
                .getBytes(StandardCharsets.UTF_8)
                .length;

        if (passwordBytes > 72) {
            throw new InvalidRegistrationException(
                    "Password must not exceed 72 UTF-8 bytes"
            );
        }

        Merchant merchant = new Merchant(
                businessName,
                COUNTRY,
                DEFAULT_CURRENCY,
                TIMEZONE
        );
        Merchant savedMerchant = merchantRepository.save(merchant);

        User owner = new User(
                savedMerchant,
                email,
                ownerName,
                UserRole.OWNER
        );
        owner.updateStatus(UserStatus.ACTIVE);

        User savedOwner = userRepository.save(owner);

        String passwordHash = passwordEncoder.encode(request.password());
        UserAuthAccount authAccount = UserAuthAccount.local(
                savedOwner,
                passwordHash
        );
        userAuthAccountRepository.save(authAccount);

        String accessToken = jwtService.generateToken(
                savedOwner.getId(),
                savedMerchant.getId(),
                savedOwner.getRole().name()
        );

        CurrentUserResponse currentUser = new CurrentUserResponse(
                savedOwner.getId(),
                savedMerchant.getId(),
                savedOwner.getEmail(),
                savedOwner.getDisplayName(),
                savedOwner.getRole(),
                savedOwner.getStatus()
        );

        return new RegistrationResponse(
                savedMerchant.getMerchantCode(),
                accessToken,
                "Bearer",
                jwtService.getExpiration(),
                currentUser
        );
    }
}