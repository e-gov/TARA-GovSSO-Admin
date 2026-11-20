package ee.ria.tara.service.helper;

import ee.ria.tara.configuration.providers.AdminConfigurationProvider;
import ee.ria.tara.controllers.exception.InvalidDataException;
import ee.ria.tara.model.Client;
import ee.ria.tara.model.ClientEudiSettings;
import ee.ria.tara.model.NameTranslations;
import ee.ria.tara.model.ShortNameTranslations;
import ee.ria.tara.repository.ClientRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static ee.ria.tara.model.InstitutionType.TypeEnum.PRIVATE;
import static ee.ria.tara.model.InstitutionType.TypeEnum.PUBLIC;
import static ee.ria.tara.service.helper.ClientScopes.SCOPE_EUDI;
import static ee.ria.tara.service.helper.ClientScopes.SCOPE_OPENID;
import static ee.ria.tara.service.helper.ClientScopes.SCOPE_REPRESENTEE;
import static ee.ria.tara.service.helper.ClientScopes.SCOPE_REPRESENTEE_LIST;
import static ee.ria.tara.service.helper.ClientScopes.SCOPE_AUTH_HANDOVER;
import static ee.ria.tara.service.helper.ClientTestHelper.REGISTRATION_CERTIFICATE;
import static ee.ria.tara.service.helper.ClientTestHelper.registrationCertificate;
import static ee.ria.tara.service.helper.ClientTestHelper.validSSOClient;
import static ee.ria.tara.service.helper.ClientTestHelper.validSecuredAppSsoClient;
import static ee.ria.tara.service.helper.ClientTestHelper.validTARAClient;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

@ActiveProfiles("test")
class ClientValidatorTest {

    private static final String ALLOWED_CHARS = "-%_!:.~'()*abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String ALLOWED_PARAM = ALLOWED_CHARS + "=" + ALLOWED_CHARS;

    private final ClientRepository clientRepository = mock(ClientRepository.class);
    private final AdminConfigurationProvider adminConfigurationProvider = mock(AdminConfigurationProvider.class);
    private final ClientValidator clientValidator = new ClientValidator(adminConfigurationProvider, clientRepository);

    @BeforeEach
    void setUp() {
        doReturn(38).when(adminConfigurationProvider).getMaxShortNameLength();
        doReturn(150).when(adminConfigurationProvider).getMaxNameLength();
    }

    @Test
    void validateClient_ssoMode_successfulValidation() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        Client client = validSSOClient();
        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_taraMode_successfulValidation() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();
        Client client = validTARAClient();
        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_ssoClientNameMissing_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setClientName(new NameTranslations());

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.sso.clientName"));
    }
    @Test
    void validateClient_ssoClientNameNull_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setClientName(null);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.sso.clientName"));
    }

    @Test
    void validateClient_ssoClientShortNameMissing_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setClientShortName(new ShortNameTranslations());

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.sso.clientShortName"));
    }

    @Test
    void validateClient_ssoClientShortNameNull_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setClientShortName(null);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.sso.clientShortName"));
    }

    @Test
    void validateClient_taraNameMissing_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setClientName(new NameTranslations());

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.sso.clientName"));    }

    @Test
    void validateClient_taraShortNameMissing_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setClientShortName(new ShortNameTranslations());

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.sso.clientShortName"));
    }

    @Test
    void validateClient_taraNameNull_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setClientName(null);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.sso.clientName"));
    }

    @Test
    void validateClient_taraShortNameNull_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setClientShortName(null);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.sso.clientShortName"));
    }

    @Test
    void validateClient_taraShortNameTooLong_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();
        doReturn(38).when(adminConfigurationProvider).getMaxShortNameLength();

        String thirtyNineCharString = "123456789012345678901234567890123456789";
        Client client = validTARAClient();

        ShortNameTranslations shortNameTranslations = new ShortNameTranslations();
        shortNameTranslations.setEt(thirtyNineCharString);
        client.setClientShortName(shortNameTranslations);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertEquals("Client.shortName.tooLong", exception.getMessage());
        Assertions.assertArrayEquals(new Object[]{38}, exception.getArgs());
    }

    @Test
    void validateClient_taraShortNameWithMaxLength_valid() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        String thirtyEightCharacterString = "12345678901234567890123456789012345678";
        Client client = validTARAClient();

        ShortNameTranslations shortNameTranslations = new ShortNameTranslations();
        shortNameTranslations.setEt(thirtyEightCharacterString);
        client.setClientShortName(shortNameTranslations);

        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_taraShortNameWithNonUcs2Characters_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        String nonUcs2String = "abc-\uD83D\uDE00";
        Client client = validTARAClient();

        ShortNameTranslations shortNameTranslations = new ShortNameTranslations();
        shortNameTranslations.setEt(nonUcs2String);
        client.setClientShortName(shortNameTranslations);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.shortName.forbiddenCharacters"));
    }

    @Test
    void validateClient_ssoBackchannelLogoutUriUriMissing_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setBackchannelLogoutUri(null);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.backchannelUri.missing"));
    }

    @Test
    void validateClient_ssoScopeMissing_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setScope(Collections.emptyList());

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.scope.missing"));
    }

    @Test
    void validateClient_taraScopeMissing_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setScope(Collections.emptyList());

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.scope.missing"));
    }

    @Test
    void validateClient_ssoPostLogoutUriUriMissing_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setPostLogoutRedirectUris(null);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.postLogoutRedirectUri.missing"));
    }

    @Test
    void validateClient_ssoPostLogoutUriUriInvalid_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setPostLogoutRedirectUris(Arrays.asList("invalid.uri¤", "valid-uri.com"));

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.postLogoutRedirectUri.missing"));
    }

    @Test
    void validateClient_ssoRedirectUriUriInvalid_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setRedirectUris(Arrays.asList("invalid.uri¤", "valid-uri.com"));

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.redirectUri.missing"));
    }

    @Test
    void validateClient_taraPostLogoutRedirectUriPresent_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setPostLogoutRedirectUris(List.of("valid-uri.com"));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Post logout redirect uris must not be set in TARA mode"));
    }

    @Test
    void validateClient_taraBackchannelLogoutUriPresent_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setBackchannelLogoutUri("valid-uri.com");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Backchannel logout uri must not be set in TARA mode"));
    }

    @Test
    void validateClient_taraRedirectUriUriInvalid_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setRedirectUris(Arrays.asList("invalid.uri¤", "valid-uri.com"));

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.redirectUri.missing"));
    }

    @Test
    void validateClient_ssoEidasRequesterIdSet_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setEidasRequesterId("Some-value");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("eIDAS RequesterID must not be set in SSO mode"));
    }

    @Test
    void validateClient_taraEidasRequesterIdMissing_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setEidasRequesterId("");

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PRIVATE));
        Assertions.assertTrue(exception.getMessage().contains("Client.eidasRequesterId.missing"));
    }

    @Test
    void validateClient_taraClientAlreadyExistsWithEidasRequesterId_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        doReturn(new ee.ria.tara.repository.model.Client())
                .when(clientRepository)
                .findByEidasRequesterId(client.getEidasRequesterId());

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PRIVATE));
        Assertions.assertTrue(exception.getMessage().contains("Client.eidasRequesterId.exists"));
    }

    @Test
    void validateClient_ssoClientWithTooLargeLogo_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setClientLogo(new byte[100 * 1024 + 1]);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.logo.tooLarge"));
    }

    @Test
    void validateClient_taraClientWithLogo_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setClientLogo(new byte[10240]);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PRIVATE));
        Assertions.assertTrue(exception.getMessage().contains("Client logo must not be set in TARA mode"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.2.3.4", "1:2:3:4:5:6:7:8", "1.2.0.0/16", "1.*.1-3.1-4", "1111:222::/64", "1:2:*:4:5-10:6:7"})
    void validateClient_taraClientIpAddressValid_successfulValidation(String ipAddress) {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setTokenRequestAllowedIpAddresses(List.of(ipAddress));

        clientValidator.validateClient(client, PUBLIC);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.1.1.1.1", "1.1.a.1", "1111.1.1.1", "999.1.1.1", "1.1.1.1+1.1.1.1","1:2:3:4:5:6:7", " "})
    void validateClient_taraClientIpAddressInvalid_exceptionThrown(String ipAddress) {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setTokenRequestAllowedIpAddresses(List.of(ipAddress));

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.tokenRequestAllowedIpAddresses.invalidIp"));
    }

    @Test
    void validateClient_usingJwtAccessTokenStrategyWithAccessTokenAudienceUris_successfulValidation() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setAccessTokenJwtEnabled(true);
        client.setAccessTokenAudienceUris(List.of("https://test"));

        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_usingJwtAccessTokenStrategyWithAccessTokenLifespan_successfulValidation() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofMinutes(15)).when(adminConfigurationProvider).getMaxAccessTokenLifespan();

        Client client = validSSOClient();
        client.setAccessTokenJwtEnabled(true);
        client.setAccessTokenAudienceUris(List.of("https://test"));
        client.setAccessTokenLifespan("15m");

        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_whenAccessTokenLifespanTooLong_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofMinutes(15)).when(adminConfigurationProvider).getMaxAccessTokenLifespan();

        Client client = validSSOClient();
        client.setAccessTokenJwtEnabled(true);
        client.setAccessTokenAudienceUris(List.of("https://test"));
        client.setAccessTokenLifespan("15m1s");

        InvalidDataException exception = assertThrows(InvalidDataException.class,
            () -> clientValidator.validateClient(client, PUBLIC));

        assertAll(
            () -> assertThat(exception.getMessage()).isEqualTo("Client.accessTokenLifespan.tooLong"),
            () -> assertThat(exception.getArgs()).containsExactly("15m")
        );
    }

    @Test
    void validateClient_whenAccessTokenLifespanTooShort_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setAccessTokenJwtEnabled(true);
        client.setAccessTokenAudienceUris(List.of("https://test"));
        client.setAccessTokenLifespan("0m");

        InvalidDataException exception = assertThrows(InvalidDataException.class,
            () -> clientValidator.validateClient(client, PUBLIC));

        assertAll(
            () -> assertThat(exception.getMessage()).isEqualTo("Client.accessTokenLifespan.tooShort"),
            () -> assertThat(exception.getArgs()).containsExactly("1s")
        );
    }

    @Test
    void validateClient_givenJwtAccessTokenLifespanWithoutSsoMode_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setAccessTokenLifespan("90s");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
            () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("JWT access token lifespan must not be set in TARA mode"));
    }

    @Test
    void validateClient_givenJwtAccessTokenLifespanWhenAccessTokenJwtIsNotEnabled_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setAccessTokenLifespan("90s");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
            () -> clientValidator.validateClient(client, PUBLIC));

        assertThat(exception.getMessage()).isEqualTo("JWT access token lifespan must not be set if access token JWT strategy is not enabled");
    }

    @ParameterizedTest
    @ValueSource(strings = {"test", "https://user:password@example.com", "https://test#fragment"})
    void validateClient_usingJwtAccessTokenStrategyWithInvalidAccessTokenAudienceUris_exceptionThrown(String uri) {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setAccessTokenJwtEnabled(true);
        client.setAccessTokenAudienceUris(List.of(uri));

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.accessTokenAudienceUri.missing"));
    }

    @Test
    void validateClient_usingJwtAccessTokenStrategyWithoutAccessTokenAudienceUris_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setAccessTokenJwtEnabled(true);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.accessTokenAudienceUri.missing"));
    }

    @Test
    void validateClient_withJwtServiceUrisWithoutSsoMode_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setAccessTokenAudienceUris(List.of("https://test"));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("JWT service uris must not be set in TARA mode"));
    }

    @Test
    void validateClient_usingJwtAccessTokenStrategyWithoutSsoMode_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setAccessTokenJwtEnabled(true);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Access token JWT enabled must not be set to true in TARA mode"));
    }

    @Test
    void validateClient_withJwtServiceUrisWhenAccessTokenJwtIsNotEnabled_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setAccessTokenAudienceUris(List.of("https://test"));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Access token audience uris must not be set if access token JWT strategy is not enabled"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void validateClient_taraModeEudiScopeWithoutRegistrationCertificate_exceptionThrown(String registrationCertificate) {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setScope(List.of(SCOPE_OPENID, SCOPE_EUDI));
        client.setEudiSettings(new ClientEudiSettings().registrationCertificate(registrationCertificate));

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.eudiSettings.registrationCertificate.missing"));
    }

    @Test
    void validateClient_taraModeEudiScopeWithoutEudiSettings_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setScope(List.of(SCOPE_OPENID, SCOPE_EUDI));
        client.setEudiSettings(null);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.eudiSettings.registrationCertificate.missing"));
    }

    @ParameterizedTest
    @MethodSource("invalidRegistrationCertificates")
    void validateClient_taraModeEudiScopeWithInvalidRegistrationCertificate_exceptionThrown(String registrationCertificate) {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setScope(List.of(SCOPE_OPENID, SCOPE_EUDI));
        client.setEudiSettings(new ClientEudiSettings().registrationCertificate(registrationCertificate));

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.eudiSettings.registrationCertificate.invalid"));
    }

    static List<String> invalidRegistrationCertificates() {
        return List.of(
                "registration-certificate",
                REGISTRATION_CERTIFICATE.substring(0, REGISTRATION_CERTIFICATE.lastIndexOf('.')),
                REGISTRATION_CERTIFICATE + ".c2lnbmF0dXJl",
                REGISTRATION_CERTIFICATE.replaceFirst("\\.", ".\n"),
                REGISTRATION_CERTIFICATE.replaceFirst("\\.", " ."),
                "{\"protected\":\"eyJ0eXAiOiJyYy13cnArand0In0\",\"payload\":\"e30\",\"signature\":\"c2ln\"}",
                registrationCertificate("{\"typ\":\"JWT\",\"alg\":\"ES256\"}"),
                registrationCertificate("{\"alg\":\"ES256\"}"),
                registrationCertificate("{\"typ\":[\"rc-wrp+jwt\"],\"alg\":\"ES256\"}"),
                registrationCertificate("[\"rc-wrp+jwt\"]"),
                registrationCertificate("typ=rc-wrp+jwt"),
                "A" + REGISTRATION_CERTIFICATE.substring(REGISTRATION_CERTIFICATE.indexOf('.')));
    }

    @ParameterizedTest
    @ValueSource(strings = {"rc-wrp+jwt", "RC-WRP+JWT"})
    void validateClient_taraModeEudiScopeWithRegistrationCertificate_successfulValidation(String type) {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setScope(List.of(SCOPE_OPENID, SCOPE_EUDI));
        client.setEudiSettings(new ClientEudiSettings()
                .registrationCertificate(registrationCertificate("{\"typ\":\"" + type + "\",\"alg\":\"ES256\"}")));

        assertDoesNotThrow(() -> clientValidator.validateClient(client, PUBLIC));
    }

    @ParameterizedTest
    @ValueSource(strings = {"%s\n", "%s\r\n", " %s", "\t%s ", "\n%s\n"})
    void validateClient_taraModeEudiScopeWithWhitespaceAroundRegistrationCertificate_successfulValidation(String format) {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setScope(List.of(SCOPE_OPENID, SCOPE_EUDI));
        client.setEudiSettings(new ClientEudiSettings()
                .registrationCertificate(String.format(format, REGISTRATION_CERTIFICATE)));

        assertDoesNotThrow(() -> clientValidator.validateClient(client, PUBLIC));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"registration-certificate"})
    void validateClient_taraModeWithoutEudiScope_registrationCertificateNotValidated(String registrationCertificate) {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setEudiSettings(new ClientEudiSettings().registrationCertificate(registrationCertificate));

        assertDoesNotThrow(() -> clientValidator.validateClient(client, PUBLIC));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"registration-certificate"})
    void validateClient_ssoMode_registrationCertificateNotValidated(String registrationCertificate) {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setScope(List.of(SCOPE_OPENID, SCOPE_EUDI));
        client.setEudiSettings(new ClientEudiSettings().registrationCertificate(registrationCertificate));

        assertDoesNotThrow(() -> clientValidator.validateClient(client, PUBLIC));
    }

    @Test
    void validateClient_withPaasukeParametersWithoutSsoMode_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setPaasukeParameters("ns=A");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Paasuke parameters must not be set in TARA mode"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"=", "a&", "&a", "a==", "a=a=a", "a&&a", "a\n",
            "\0", "\b", "\t", "\n", "\f", "\r", " ", "\"", "#", "$", "&", "+", ",", "/", ";", "<", "=", ">", "?", "@", "[", "\\", "]", "^", "`", "{", "|", "}", "õ"
    })
    void validateClient_withPaasukeParameters_exceptionThrown(String queryParameters) {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setScope(List.of(SCOPE_REPRESENTEE));
        client.setPaasukeParameters(queryParameters);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client.paasukeParameters.invalid"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "a=", "a=a", "a=a&a", "a=a&a=", "a&a=a", "a=a&a=a", "a&a",
            "a&a&a", "a&a&a=", "a&a&a=a",
            ALLOWED_PARAM + "&" +  ALLOWED_PARAM + "&" + ALLOWED_PARAM})
    void validateClient_withPaasukeParameters_successfulValidation(String queryParameters) {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setScope(List.of(SCOPE_REPRESENTEE));
        client.setPaasukeParameters(queryParameters);

        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_withPaasukeParametersAndScopeRepresenteeList_successfulValidation() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setScope(List.of(SCOPE_REPRESENTEE_LIST));
        client.setPaasukeParameters("a=a");

        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_withPaasukeParametersWithoutRepresenteeScope_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setPaasukeParameters("a=a");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Paasuke parameters must not be set without representee.* or representee_list scope"));
    }

    @Test
    void validateClient_fullNameTooLong_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();
        doReturn(150).when(adminConfigurationProvider).getMaxNameLength();

        String tooLong = "a".repeat(151);
        Client client = validTARAClient();

        NameTranslations nameTranslations = new NameTranslations();
        nameTranslations.setEt(tooLong);
        client.setClientName(nameTranslations);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertEquals("Client.name.tooLong", exception.getMessage());
        Assertions.assertArrayEquals(new Object[]{150}, exception.getArgs());
    }

    @Test
    void validateClient_fullNameWithMaxLength_valid() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        String maxLength = "a".repeat(150);
        Client client = validTARAClient();

        NameTranslations nameTranslations = new NameTranslations();
        nameTranslations.setEt(maxLength);
        client.setClientName(nameTranslations);

        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_skipUserConsentContainsSelf_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setSkipUserConsentClientIds(List.of(client.getClientId()));

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.skipUserConsent.clients.invalid"));
    }

    @Test
    void validateClient_skipUserConsentContainsNonExistingClient_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setSkipUserConsentClientIds(List.of("non-existing"));

        doReturn(Collections.emptyList()).when(clientRepository).findAll();

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.skipUserConsent.clients.missing"));
    }

    @Test
    void validateClient_taraClientWithClientTypeSet_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setClientType(Client.ClientTypeEnum.DEFAULT);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));
        Assertions.assertTrue(exception.getMessage().contains("Client type must not be set in TARA mode"));
    }

    @Test
    void validateClient_ssoClientWithClientTypeSet_successfulValidation() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSecuredAppSsoClient();
        client.setSessionLifespan("30d");

        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_taraClientWithNullClientType_successfulValidation() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setClientType(null);

        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_skipUserConsentValid_successfulValidation() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setSkipUserConsentClientIds(List.of("other-client"));

        ee.ria.tara.repository.model.Client repoClient = new ee.ria.tara.repository.model.Client();
        repoClient.setClientId("other-client");

        doReturn(List.of(repoClient)).when(clientRepository).findAll();

        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_securedAppWithValidSessionLifespan_successfulValidation() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSecuredAppSsoClient();
        client.setSessionLifespan("30d");

        clientValidator.validateClient(client, PUBLIC);
    }

    @Test
    void validateClient_securedAppMissingSessionLifespan_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSecuredAppSsoClient();
        client.setSessionLifespan(null);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.sessionLifespan.missing"));
    }

    @Test
    void validateClient_whenSessionLifespanTooLong_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSecuredAppSsoClient();
        client.setSessionLifespan("30d1h");

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        assertAll(
            () -> assertThat(exception.getMessage()).isEqualTo("Client.sessionLifespan.tooLong"),
            () -> assertThat(exception.getArgs()).containsExactly("30d")
        );
    }

    @Test
    void validateClient_whenSessionLifespanTooShort_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSecuredAppSsoClient();
        client.setSessionLifespan("0d");

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        assertAll(
            () -> assertThat(exception.getMessage()).isEqualTo("Client.sessionLifespan.tooShort"),
            () -> assertThat(exception.getArgs()).containsExactly("1h")
        );
    }

    @Test
    void validateClient_givenSessionLifespanInTaraMode_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setSessionLifespan("30d");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Session lifespan must not be set in TARA mode"));
    }

    @Test
    void validateClient_givenSessionLifespanForDefaultClientType_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setClientType(Client.ClientTypeEnum.DEFAULT);
        client.setSessionLifespan("30d");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Session lifespan must not be set for non-SECURED_APP client type"));
    }

    @Test
    void validateClient_securedAppMissingAuthHandoverScope_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSSOClient();
        client.setClientType(Client.ClientTypeEnum.SECURED_APP);
        client.setAllowSecuredAppWebSession(null);
        client.setSessionLifespan("30d");

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.authHandoverScope.missing"));
    }

    @Test
    void validateClient_taraClientWithAllowSecuredAppWebSessionSet_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setAllowSecuredAppWebSession(false);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Allow SECURED_APP web session must not be set in TARA mode"));
    }

    @Test
    void validateClient_defaultClientTypeWithAllowSecuredAppWebSession_successfulValidation() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setAllowSecuredAppWebSession(true);

        assertDoesNotThrow(() -> clientValidator.validateClient(client, PUBLIC));
    }

    @Test
    void validateClient_defaultClientTypeWithoutAllowSecuredAppWebSession_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setAllowSecuredAppWebSession(null);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.allowSecuredAppWebSession.missing"));
    }

    @Test
    void validateClient_nullClientTypeWithoutAllowSecuredAppWebSession_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setClientType(null);
        client.setAllowSecuredAppWebSession(null);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.allowSecuredAppWebSession.missing"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void validateClient_securedAppWithAllowSecuredAppWebSessionSet_exceptionThrown(boolean allowSecuredAppWebSession) {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSecuredAppSsoClient();
        client.setSessionLifespan("30d");
        client.setAllowSecuredAppWebSession(allowSecuredAppWebSession);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.allowSecuredAppWebSession.notAllowed"));
    }

    @Test
    void validateClient_defaultClientTypeWithValidSecuredAppSessionMaxDuration_successfulValidation() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSSOClient();
        client.setAllowSecuredAppWebSession(true);
        client.setSecuredAppSessionMaxDuration("12h");

        assertDoesNotThrow(() -> clientValidator.validateClient(client, PUBLIC));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1h", "30d"})
    void validateClient_securedAppSessionMaxDurationAtAllowedLimit_successfulValidation(String securedAppSessionMaxDuration) {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSSOClient();
        client.setAllowSecuredAppWebSession(true);
        client.setSecuredAppSessionMaxDuration(securedAppSessionMaxDuration);

        assertDoesNotThrow(() -> clientValidator.validateClient(client, PUBLIC));
    }

    @Test
    void validateClient_whenSecuredAppSessionMaxDurationTooLong_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSSOClient();
        client.setAllowSecuredAppWebSession(true);
        client.setSecuredAppSessionMaxDuration("30d1h");

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        assertAll(
            () -> assertThat(exception.getMessage()).isEqualTo("Client.securedAppSessionMaxDuration.tooLong"),
            () -> assertThat(exception.getArgs()).containsExactly("30d")
        );
    }

    @Test
    void validateClient_whenSecuredAppSessionMaxDurationTooShort_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSSOClient();
        client.setAllowSecuredAppWebSession(true);
        client.setSecuredAppSessionMaxDuration("30m");

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        assertAll(
            () -> assertThat(exception.getMessage()).isEqualTo("Client.securedAppSessionMaxDuration.tooShort"),
            () -> assertThat(exception.getArgs()).containsExactly("1h")
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "12", "12 hours", "99999999999999999999d", "999999999999999d"})
    void validateClient_whenSecuredAppSessionMaxDurationHasInvalidFormat_exceptionThrown(String securedAppSessionMaxDuration) {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setAllowSecuredAppWebSession(true);
        client.setSecuredAppSessionMaxDuration(securedAppSessionMaxDuration);

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        assertThat(exception.getMessage()).isEqualTo("Client.securedAppSessionMaxDuration.invalid");
    }

    @Test
    void validateClient_givenSecuredAppSessionMaxDurationInTaraMode_exceptionThrown() {
        doReturn(false).when(adminConfigurationProvider).isSsoMode();

        Client client = validTARAClient();
        client.setSecuredAppSessionMaxDuration("12h");

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("SECURED_APP session max duration must not be set in TARA mode"));
    }

    @Test
    void validateClient_securedAppWithSecuredAppSessionMaxDuration_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();
        doReturn(Duration.ofDays(30)).when(adminConfigurationProvider).getMaxSessionDuration();

        Client client = validSecuredAppSsoClient();
        client.setSessionLifespan("30d");
        client.setSecuredAppSessionMaxDuration("12h");

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.securedAppSessionMaxDuration.notAllowed"));
    }

    @Test
    void validateClient_givenSecuredAppSessionMaxDurationWithoutAllowSecuredAppWebSession_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setAllowSecuredAppWebSession(false);
        client.setSecuredAppSessionMaxDuration("12h");

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.securedAppSessionMaxDuration.webSessionNotAllowed"));
    }

    @Test
    void validateClient_nonSecuredAppWithAuthHandoverScope_exceptionThrown() {
        doReturn(true).when(adminConfigurationProvider).isSsoMode();

        Client client = validSSOClient();
        client.setClientType(Client.ClientTypeEnum.DEFAULT);
        client.setScope(List.of(SCOPE_OPENID, SCOPE_AUTH_HANDOVER));

        InvalidDataException exception = assertThrows(InvalidDataException.class,
                () -> clientValidator.validateClient(client, PUBLIC));

        Assertions.assertTrue(exception.getMessage().contains("Client.authHandoverScope.notAllowed"));
    }

}
