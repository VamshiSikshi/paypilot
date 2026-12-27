package com.paypilot.backend.service;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.merchant.MerchantStatus;
import com.paypilot.backend.domain.user.AuthProvider;
import com.paypilot.backend.domain.user.User;
import com.paypilot.backend.domain.user.UserAuthAccount;
import com.paypilot.backend.domain.user.UserAuthAccountRepository;
import com.paypilot.backend.domain.user.UserRepository;
import com.paypilot.backend.domain.user.UserRole;
import com.paypilot.backend.domain.user.UserStatus;
import com.paypilot.backend.dto.auth.RegisterRequest;
import com.paypilot.backend.dto.auth.RegistrationResponse;
import com.paypilot.backend.security.JwtService;
import com.paypilot.backend.service.impl.MerchantRegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.dao.DataIntegrityViolationException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@DataJpaTest(properties = "spring.flyway.enabled=false")
@Import({
        MerchantRegistrationService.class,
        MerchantRegistrationIntegrationTest.PasswordConfig.class
})
class MerchantRegistrationIntegrationTest {

    @Autowired
    private MerchantRegistrationService registrationService;

    @Autowired
    private MerchantRepository merchantRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoSpyBean
    private UserAuthAccountRepository userAuthAccountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void shouldRegisterMerchantOwnerAndLocalAuthAccount() {
        given(jwtService.generateToken(anyLong(), anyLong(), anyString()))
                .willReturn("test-access-token");

        given(jwtService.getExpiration()).willReturn(86400000L);

        RegisterRequest request = new RegisterRequest(
                "  PayPilot Test Business  ",
                "  Test Owner  ",
                "  OWNER@EXAMPLE.COM  ",
                "StrongPassword123"
        );

        RegistrationResponse response = registrationService.register(request);

        assertThat(response.merchantCode()).startsWith("PP-");
        assertThat(response.accessToken()).isEqualTo("test-access-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(86400000L);

        Merchant merchant = merchantRepository.findAll()
                .stream()
                .filter(item -> item.getMerchantCode()
                        .equals(response.merchantCode()))
                .findFirst()
                .orElseThrow();

        assertThat(merchant.getBusinessName())
                .isEqualTo("PayPilot Test Business");
        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.ACTIVE);
        assertThat(merchant.getRazorpayAccountId()).isNull();

        User owner = userRepository.findAll()
                .stream()
                .filter(item -> item.getEmail()
                        .equals("owner@example.com"))
                .findFirst()
                .orElseThrow();

        assertThat(owner.getMerchant().getId()).isEqualTo(merchant.getId());
        assertThat(owner.getDisplayName()).isEqualTo("Test Owner");
        assertThat(owner.getRole()).isEqualTo(UserRole.OWNER);
        assertThat(owner.getStatus()).isEqualTo(UserStatus.ACTIVE);

        UserAuthAccount account = userAuthAccountRepository
                .findByUserMerchantIdAndUserEmail(
                        merchant.getId(),
                        "owner@example.com"
                )
                .orElseThrow();

        assertThat(account.getProvider()).isEqualTo(AuthProvider.LOCAL);
        assertThat(account.getPasswordHash()).isNotBlank();
        assertThat(account.getPasswordHash())
                .isNotEqualTo("StrongPassword123");
        assertThat(passwordEncoder.matches(
                "StrongPassword123",
                account.getPasswordHash()
        )).isTrue();
        assertThat(account.getProviderUserId()).isNull();
    }

    @TestConfiguration
    static class PasswordConfig {

        @Bean
        PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder();
        }
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRollbackMerchantAndOwnerWhenAuthAccountCreationFails() {
        given(jwtService.generateToken(anyLong(), anyLong(), anyString()))
                .willReturn("test-access-token");

        doThrow(new DataIntegrityViolationException("Simulated database failure"))
                .when(userAuthAccountRepository)
                .save(any(UserAuthAccount.class));

        RegisterRequest request = new RegisterRequest(
                "Rollback Test Business",
                "Rollback Owner",
                "rollback@example.com",
                "StrongPassword123"
        );

        assertThatThrownBy(() -> registrationService.register(request))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(merchantRepository.findAll())
                .noneMatch(merchant ->
                        merchant.getBusinessName().equals("Rollback Test Business"));

        assertThat(userRepository.findAll())
                .noneMatch(user ->
                        user.getEmail().equals("rollback@example.com"));
    }

    @Test
    void shouldAllowSameEmailForDifferentMerchants() {
        given(jwtService.generateToken(anyLong(), anyLong(), anyString()))
                .willReturn("test-access-token");

        given(jwtService.getExpiration()).willReturn(86400000L);

        RegisterRequest firstRequest = new RegisterRequest(
                "First Business",
                "First Owner",
                "shared@example.com",
                "StrongPassword123"
        );

        RegisterRequest secondRequest = new RegisterRequest(
                "Second Business",
                "Second Owner",
                "shared@example.com",
                "StrongPassword123"
        );

        RegistrationResponse firstResponse =
                registrationService.register(firstRequest);

        RegistrationResponse secondResponse =
                registrationService.register(secondRequest);

        assertThat(firstResponse.merchantCode())
                .isNotEqualTo(secondResponse.merchantCode());

        assertThat(firstResponse.user().email())
                .isEqualTo(secondResponse.user().email());

        assertThat(firstResponse.user().merchantId())
                .isNotEqualTo(secondResponse.user().merchantId());

        assertThat(userRepository.findAll())
                .filteredOn(user -> user.getEmail().equals("shared@example.com"))
                .hasSize(2);
    }

    @Test
    void shouldRejectDuplicateEmailWithinSameMerchant() {
        Merchant merchant = merchantRepository.save(
                new Merchant(
                        "Duplicate Test Business",
                        "IN",
                        "INR",
                        "Asia/Kolkata"
                )
        );

        User firstUser = userRepository.save(
                new User(
                        merchant,
                        "duplicate@example.com",
                        "First Owner",
                        UserRole.OWNER
                )
        );

        User duplicateUser = new User(
                merchant,
                "duplicate@example.com",
                "Second Owner",
                UserRole.OWNER
        );

        assertThatThrownBy(() -> {
            userRepository.saveAndFlush(duplicateUser);
        }).isInstanceOf(Exception.class);
    }
}