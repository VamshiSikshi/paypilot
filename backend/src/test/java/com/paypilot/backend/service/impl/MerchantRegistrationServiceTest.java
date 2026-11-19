package com.paypilot.backend.service.impl;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.user.AuthProvider;
import com.paypilot.backend.domain.user.User;
import com.paypilot.backend.domain.user.UserAuthAccount;
import com.paypilot.backend.domain.user.UserAuthAccountRepository;
import com.paypilot.backend.domain.user.UserRepository;
import com.paypilot.backend.domain.user.UserRole;
import com.paypilot.backend.domain.user.UserStatus;
import com.paypilot.backend.dto.auth.RegisterRequest;
import com.paypilot.backend.dto.auth.RegistrationResponse;
import com.paypilot.backend.exception.InvalidRegistrationException;
import com.paypilot.backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MerchantRegistrationServiceTest {

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserAuthAccountRepository userAuthAccountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private MerchantRegistrationService registrationService;

    @Test
    void shouldRegisterMerchantOwnerAndLocalAuthAccount() {
        stubSuccessfulRegistration();
        RegisterRequest request = new RegisterRequest(
                "Test Business",
                "Merchant Owner",
                "owner@example.com",
                "StrongPass123"
        );

        RegistrationResponse response = registrationService.register(request);

        ArgumentCaptor<Merchant> merchantCaptor =
                ArgumentCaptor.forClass(Merchant.class);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        ArgumentCaptor<UserAuthAccount> authCaptor =
                ArgumentCaptor.forClass(UserAuthAccount.class);

        verify(merchantRepository).save(merchantCaptor.capture());
        verify(userRepository).save(userCaptor.capture());
        verify(userAuthAccountRepository).save(authCaptor.capture());

        Merchant merchant = merchantCaptor.getValue();
        User owner = userCaptor.getValue();
        UserAuthAccount authAccount = authCaptor.getValue();

        assertEquals("Test Business", merchant.getBusinessName());
        assertEquals("IN", merchant.getCountry());
        assertEquals("INR", merchant.getDefaultCurrency());
        assertEquals("Asia/Kolkata", merchant.getTimezone());
        assertNull(merchant.getRazorpayAccountId());
        assertNotNull(merchant.getMerchantCode());
        assertTrue(merchant.getMerchantCode().startsWith("PP-"));

        assertEquals("owner@example.com", owner.getEmail());
        assertEquals("Merchant Owner", owner.getDisplayName());
        assertEquals(UserRole.OWNER, owner.getRole());
        assertEquals(UserStatus.ACTIVE, owner.getStatus());
        assertSame(merchant, owner.getMerchant());

        assertEquals(AuthProvider.LOCAL, authAccount.getProvider());
        assertNull(authAccount.getProviderUserId());
        assertEquals(
                "bcrypt-hashed-password",
                authAccount.getPasswordHash()
        );
        assertSame(owner, authAccount.getUser());

        assertEquals(merchant.getMerchantCode(), response.merchantCode());
        assertEquals("registration-jwt", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(3600L, response.expiresIn());
        assertEquals("owner@example.com", response.user().email());
        assertEquals(UserRole.OWNER, response.user().role());

        verify(passwordEncoder).encode("StrongPass123");
        verify(jwtService).generateToken(
                nullable(Long.class),
                nullable(Long.class),
                eq("OWNER")
        );
    }

    @Test
    void shouldNormalizeOwnerEmail() {
        stubSuccessfulRegistration();
        RegisterRequest request = new RegisterRequest(
                "Test Business",
                "Merchant Owner",
                "  OWNER@EXAMPLE.COM  ",
                "StrongPass123"
        );

        RegistrationResponse response = registrationService.register(request);

        assertEquals("owner@example.com", response.user().email());
    }

    @Test
    void shouldRejectPasswordExceeding72Utf8BytesBeforeSavingMerchant() {
        String oversizedPassword = "é".repeat(37);

        assertEquals(
                74,
                oversizedPassword.getBytes(
                        java.nio.charset.StandardCharsets.UTF_8
                ).length
        );

        RegisterRequest request = new RegisterRequest(
                "Test Business",
                "Merchant Owner",
                "owner@example.com",
                oversizedPassword
        );

        assertThrows(
                InvalidRegistrationException.class,
                () -> registrationService.register(request)
        );

        verifyNoInteractions(
                merchantRepository,
                userRepository,
                userAuthAccountRepository,
                passwordEncoder,
                jwtService
        );
    }

    private void stubSuccessfulRegistration() {
        given(merchantRepository.save(any(Merchant.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        given(userRepository.save(any(User.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        given(userAuthAccountRepository.save(any(UserAuthAccount.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        given(passwordEncoder.encode("StrongPass123"))
                .willReturn("bcrypt-hashed-password");

        given(jwtService.generateToken(
                nullable(Long.class),
                nullable(Long.class),
                eq("OWNER")
        )).willReturn("registration-jwt");

        given(jwtService.getExpiration()).willReturn(3600L);
    }
}