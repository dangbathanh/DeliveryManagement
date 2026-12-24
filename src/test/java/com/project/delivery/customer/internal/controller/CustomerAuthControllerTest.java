package com.project.delivery.customer.internal.controller;

import com.project.delivery.core.exception.GlobalExceptionHandler;
import com.project.delivery.core.util.MessageCommon;
import com.project.delivery.customer.api.dto.request.CustomerRegisterRequest;
import com.project.delivery.customer.api.dto.request.CustomerResendRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.request.CustomerVerifyRegistrationOtpRequest;
import com.project.delivery.customer.api.dto.response.CustomerRegistrationOtpResponse;
import com.project.delivery.customer.api.service.CustomerRegistrationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Locale;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

@ExtendWith(MockitoExtension.class)
class CustomerAuthControllerTest {

    private static final String BASE_PATH =
            "/customer/auth";

    @Mock
    private CustomerRegistrationService customerRegistrationService;

    @Mock
    private MessageCommon messageCommon;

    @InjectMocks
    private CustomerAuthController controller;

    private MockMvc mockMvc;
    private LocalValidatorFactoryBean validator;

    @BeforeEach
    void setUp() {
        /*
         * Validation handler dùng MessageCommon để dịch message key.
         * Nội dung message không thuộc trách nhiệm của controller test.
         */
        lenient()
                .when(messageCommon.getMessage(
                        anyString(),
                        any(Object[].class)
                ))
                .thenReturn("validation-error");

        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = standaloneSetup(controller)
                .setValidator(validator)
                .setControllerAdvice(
                        new GlobalExceptionHandler(messageCommon)
                )
                .build();
    }

    @AfterEach
    void tearDown() {
        validator.close();
    }

    @Test
    void register_whenRequestIsValid_returnsRegistrationOtpResponse()
            throws Exception {
        CustomerRegisterRequest request =
                new CustomerRegisterRequest(
                        "customer@example.com",
                        "0901234567",
                        "customer-name"
                );

        CustomerRegistrationOtpResponse response =
                new CustomerRegistrationOtpResponse(
                        "customer@example.com",
                        180,
                        60,
                        600
                );

        when(customerRegistrationService.register(
                request,
                Locale.ENGLISH
        )).thenReturn(response);

        mockMvc.perform(
                        post(BASE_PATH + "/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        HttpHeaders.ACCEPT_LANGUAGE,
                                        "en"
                                )
                                .content("""
                                        {
                                          "email": "customer@example.com",
                                          "phoneNumber": "0901234567",
                                          "username": "customer-name"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("2001"))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(
                        jsonPath("$.data.email")
                                .value("customer@example.com")
                )
                .andExpect(
                        jsonPath("$.data.otpExpiresInSeconds")
                                .value(180)
                )
                .andExpect(
                        jsonPath("$.data.resendAvailableInSeconds")
                                .value(60)
                )
                .andExpect(
                        jsonPath(
                                "$.data.registrationSessionExpiresInSeconds"
                        ).value(600)
                );

        verify(customerRegistrationService).register(
                request,
                Locale.ENGLISH
        );
    }

    @Test
    void verifyOtp_whenRequestIsValid_delegatesToService()
            throws Exception {
        CustomerVerifyRegistrationOtpRequest request =
                new CustomerVerifyRegistrationOtpRequest(
                        "customer@example.com",
                        "123456",
                        "password123"
                );

        mockMvc.perform(
                        post(BASE_PATH + "/verify-otp")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "email": "customer@example.com",
                                          "otp": "123456",
                                          "password": "password123"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("2001"))
                .andExpect(jsonPath("$.message").value("Success"))
                .andExpect(jsonPath("$.data").doesNotExist());

        verify(customerRegistrationService)
                .verifyOtp(request);
    }

    @Test
    void resendOtp_whenRequestIsValid_returnsRegistrationOtpResponse()
            throws Exception {
        CustomerResendRegistrationOtpRequest request =
                new CustomerResendRegistrationOtpRequest(
                        "customer@example.com"
                );

        CustomerRegistrationOtpResponse response =
                new CustomerRegistrationOtpResponse(
                        "customer@example.com",
                        180,
                        60,
                        500
                );

        when(customerRegistrationService.resendOtp(
                request,
                Locale.ENGLISH
        )).thenReturn(response);

        mockMvc.perform(
                        post(BASE_PATH + "/resend-otp")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        HttpHeaders.ACCEPT_LANGUAGE,
                                        "en"
                                )
                                .content("""
                                        {
                                          "email": "customer@example.com"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("2001"))
                .andExpect(
                        jsonPath("$.data.email")
                                .value("customer@example.com")
                )
                .andExpect(
                        jsonPath("$.data.otpExpiresInSeconds")
                                .value(180)
                );

        verify(customerRegistrationService).resendOtp(
                request,
                Locale.ENGLISH
        );
    }

    @ParameterizedTest(name = "[{index}] {0} rejects invalid {2}")
    @MethodSource("invalidRequests")
    void endpoint_whenRequestIsInvalid_returnsValidationError(
            String path,
            String json,
            String invalidField
    ) throws Exception {
        mockMvc.perform(
                        post(path)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.code")
                                .value("error.validation")
                )
                .andExpect(
                        jsonPath("$.data." + invalidField)
                                .value("validation-error")
                );

        verifyNoInteractions(
                customerRegistrationService
        );
    }

    private static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of(
                        BASE_PATH + "/register",
                        """
                        {
                          "email": "invalid-email",
                          "phoneNumber": "0901234567",
                          "username": "customer-name"
                        }
                        """,
                        "email"
                ),
                Arguments.of(
                        BASE_PATH + "/register",
                        """
                        {
                          "email": "customer@example.com",
                          "phoneNumber": "",
                          "username": "customer-name"
                        }
                        """,
                        "phoneNumber"
                ),
                Arguments.of(
                        BASE_PATH + "/register",
                        """
                        {
                          "email": "customer@example.com",
                          "phoneNumber": "0901234567",
                          "username": ""
                        }
                        """,
                        "username"
                ),
                Arguments.of(
                        BASE_PATH + "/verify-otp",
                        """
                        {
                          "email": "customer@example.com",
                          "otp": "123456",
                          "password": "short"
                        }
                        """,
                        "password"
                ),
                Arguments.of(
                        BASE_PATH + "/verify-otp",
                        """
                        {
                          "email": "customer@example.com",
                          "otp": "123",
                          "password": "password123"
                        }
                        """,
                        "otp"
                ),
                Arguments.of(
                        BASE_PATH + "/resend-otp",
                        """
                        {
                          "email": "invalid-email"
                        }
                        """,
                        "email"
                )
        );
    }
}
