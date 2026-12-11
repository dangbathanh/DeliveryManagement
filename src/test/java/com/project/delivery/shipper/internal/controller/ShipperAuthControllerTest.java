package com.project.delivery.shipper.internal.controller;

import com.project.delivery.core.exception.GlobalExceptionHandler;
import com.project.delivery.core.util.MessageCommon;
import com.project.delivery.shipper.api.dto.request.*;
import com.project.delivery.shipper.api.dto.response.RegisterOtpResponse;
import com.project.delivery.shipper.api.service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;

import java.util.Locale;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

@ExtendWith(MockitoExtension.class)
class ShipperAuthControllerTest {
    private static final String BASE_PATH = "/shipper/auth";

    @Mock
    private ShipperRegistrationService registrationService;
    @Mock
    private ShipperLoginService loginService;
    @Mock
    private ShipperSessionService sessionService;
    @Mock
    private ShipperPasswordService passwordService;
    @Mock
    private MessageCommon messageCommon;
    @InjectMocks
    private ShipperAuthController controller;

    private MockMvc mockMvc;
    private LocalValidatorFactoryBean validator;

    @BeforeEach
    void setUp() {
        lenient().when(messageCommon.getMessage(
                anyString(),
                any(Object[].class)
        )).thenReturn("validation-error");
        validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = standaloneSetup(controller)
                .setValidator(validator)
                .setControllerAdvice(new GlobalExceptionHandler(messageCommon))
                .build();
    }

    @AfterEach
    void tearDown() {
        validator.close();
    }

    @Test
    void register_whenRequestIsValid_returnsOtpCountdown() throws Exception {
        ShipperRegisterRequest request = new ShipperRegisterRequest(
                "0901234567",
                "shipper@example.com",
                "password123"
        );
        RegisterOtpResponse response = new RegisterOtpResponse(
                "shipper@example.com",
                180,
                60,
                600
        );
        when(registrationService.register(request, Locale.ENGLISH))
                .thenReturn(response);

        mockMvc.perform(post(BASE_PATH + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                        .content("""
                                {
                                  "phoneNumber": "0901234567",
                                  "email": "shipper@example.com",
                                  "password": "password123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("2001"))
                .andExpect(jsonPath("$.data.email").value("shipper@example.com"))
                .andExpect(jsonPath("$.data.otpExpiresInSeconds").value(180))
                .andExpect(jsonPath("$.data.resendAvailableInSeconds").value(60))
                .andExpect(jsonPath("$.data.registrationSessionExpiresInSeconds").value(600));

        verify(registrationService).register(request, Locale.ENGLISH);
    }

    @Test
    void verifyOtp_whenRequestIsValid_returnsNullData() throws Exception {
        VerifyOtpRequest request = new VerifyOtpRequest(
                "shipper@example.com",
                "123456"
        );

        mockMvc.perform(post(BASE_PATH + "/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "shipper@example.com",
                                  "otp": "123456"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("2001"))
                .andExpect(jsonPath("$.data").doesNotExist());

        verify(registrationService).verifyOtp(request);
    }

    @Test
    void resendOtp_whenRequestIsValid_returnsOtpCountdown() throws Exception {
        ResendOtpRequest request = new ResendOtpRequest(
                "shipper@example.com"
        );
        RegisterOtpResponse response = new RegisterOtpResponse(
                "shipper@example.com",
                180,
                60,
                500
        );
        when(registrationService.resendOtp(request, Locale.ENGLISH))
                .thenReturn(response);

        mockMvc.perform(post(BASE_PATH + "/resend-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en")
                        .content("""
                                {"email": "shipper@example.com"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("shipper@example.com"))
                .andExpect(jsonPath("$.data.otpExpiresInSeconds").value(180));

        verify(registrationService).resendOtp(request, Locale.ENGLISH);
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void registrationEndpoint_whenRequestIsInvalid_returnsValidationError(
            String path,
            String json,
            String field
    ) throws Exception {
        mockMvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("error.validation"))
                .andExpect(jsonPath("$.data." + field).value("validation-error"));

        verifyNoInteractions(registrationService);
    }

    private static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of(
                        BASE_PATH + "/register",
                        """
                        {
                          "phoneNumber": "0901234567",
                          "email": "invalid-email",
                          "password": "password123"
                        }
                        """,
                        "email"
                ),
                Arguments.of(
                        BASE_PATH + "/register",
                        """
                        {
                          "phoneNumber": "",
                          "email": "shipper@example.com",
                          "password": "password123"
                        }
                        """,
                        "phoneNumber"
                ),
                Arguments.of(
                        BASE_PATH + "/register",
                        """
                        {
                          "phoneNumber": "0901234567",
                          "email": "shipper@example.com",
                          "password": "short"
                        }
                        """,
                        "password"
                ),
                Arguments.of(
                        BASE_PATH + "/verify-otp",
                        """
                        {
                          "email": "shipper@example.com",
                          "otp": "123"
                        }
                        """,
                        "otp"
                ),
                Arguments.of(
                        BASE_PATH + "/resend-otp",
                        """
                        {"email": "invalid-email"}
                        """,
                        "email"
                )
        );
    }
}
