package ee.ria.tara.service.helper;

import ee.ria.tara.configuration.providers.AdminConfigurationProvider;
import ee.ria.tara.controllers.exception.InvalidDataException;
import ee.ria.tara.duration.AdminDurationFormat;
import ee.ria.tara.duration.DurationFormat;
import ee.ria.tara.model.Client;
import ee.ria.tara.model.ClientEudiSettings;
import ee.ria.tara.model.ClientSecretExportSettings;
import ee.ria.tara.model.InstitutionType;
import ee.ria.tara.repository.ClientRepository;
import inet.ipaddr.AddressStringException;
import inet.ipaddr.IPAddressString;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.net.URL;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static ee.ria.tara.service.helper.ClientScopes.SCOPE_EUDI;
import static ee.ria.tara.service.helper.ClientScopes.SCOPE_REPRESENTEE;
import static ee.ria.tara.service.helper.ClientScopes.SCOPE_REPRESENTEE_LIST;
import static ee.ria.tara.service.helper.ClientScopes.SCOPE_AUTH_HANDOVER;

@Service
@RequiredArgsConstructor
public class ClientValidator {

    private static final int LOGO_ALLOWED_MAX_SIZE_IN_BYTES = 100 * 1024;
    private static final String VALID_QUERY_PARAM_VALUE = "[\\w-%!:.~'()*]";
    private static final String VALID_PAASUKE_PARAMS_PATTERN = "^"+VALID_QUERY_PARAM_VALUE+"+(="+VALID_QUERY_PARAM_VALUE+"*)?(&"+VALID_QUERY_PARAM_VALUE+"+(="+VALID_QUERY_PARAM_VALUE+"*)?)*?$";
    private static final Duration MIN_ALLOWED_ACCESS_TOKEN_LIFESPAN = Duration.ofSeconds(1);
    private static final Duration MIN_ALLOWED_SESSION_LIFESPAN = Duration.ofHours(1);
    private static final Duration MIN_ALLOWED_SECURED_APP_SESSION_MAX_DURATION = Duration.ofHours(1);
    private static final Pattern JWS_COMPACT_SERIALIZATION_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$");
    private static final String REGISTRATION_CERTIFICATE_JWS_TYPE = "rc-wrp+jwt";
    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private final AdminConfigurationProvider adminConfProvider;
    private final ClientRepository clientRepository;

    private final DurationFormat durationFormat = new AdminDurationFormat();

    public void validateClient(Client client, InstitutionType.TypeEnum institutionType) {
        if (adminConfProvider.isSsoMode() && institutionType == InstitutionType.TypeEnum.PRIVATE) {
            throw new InvalidDataException("Client.sso.privateInstitution");
        }
        validateName(client);
        validateLogo(client.getClientLogo());
        validateIpAddresses(client.getTokenRequestAllowedIpAddresses());
        validateRedirectUris(client);
        validateScopes(client);
        if (client.getSkipUserConsentClientIds() != null) {
            validateSkipUserConsentClients(client.getSkipUserConsentClientIds(), client.getClientId());
        }
        validateEidasRequesterId(client);
        validatePaasukeQueryParameters(client);
        validateEudiSettings(client);
        validateAccessTokenJwtEnabled(client);
        validateAccessTokenAudienceUris(client);
        validateAccessTokenLifespan(client);
        validateClientType(client);
        validateAllowSecuredAppWebSession(client);
        validateSecuredAppSessionMaxDuration(client);
        validateSessionLifespan(client);
        validateAuthHandoverScope(client);
        validateClientSecretExportSettings(client);
    }

    private void validateClientType(Client client) {
        if (!adminConfProvider.isSsoMode() && client.getClientType() != null) {
            throw new IllegalStateException("Client type must not be set in TARA mode");
        }
    }

    private void validateAllowSecuredAppWebSession(Client client) {
        Boolean allowSecuredAppWebSession = client.getAllowSecuredAppWebSession();
        if (!adminConfProvider.isSsoMode()) {
            if (allowSecuredAppWebSession != null) {
                throw new IllegalStateException("Allow SECURED_APP web session must not be set in TARA mode");
            }
        } else if (Client.ClientTypeEnum.SECURED_APP.equals(client.getClientType())) {
            if (allowSecuredAppWebSession != null) {
                throw new InvalidDataException("Client.allowSecuredAppWebSession.notAllowed");
            }
        } else if (allowSecuredAppWebSession == null) {
            throw new InvalidDataException("Client.allowSecuredAppWebSession.missing");
        }
    }

    private void validateSecuredAppSessionMaxDuration(Client client) {
        String securedAppSessionMaxDuration = client.getSecuredAppSessionMaxDuration();
        if (!adminConfProvider.isSsoMode()) {
            if (securedAppSessionMaxDuration != null) {
                throw new IllegalStateException("SECURED_APP session max duration must not be set in TARA mode");
            }
            return;
        }
        if (securedAppSessionMaxDuration == null) {
            return;
        }
        if (Client.ClientTypeEnum.SECURED_APP.equals(client.getClientType())) {
            throw new InvalidDataException("Client.securedAppSessionMaxDuration.notAllowed");
        }
        if (!Boolean.TRUE.equals(client.getAllowSecuredAppWebSession())) {
            throw new InvalidDataException("Client.securedAppSessionMaxDuration.webSessionNotAllowed");
        }
        validateSecuredAppSessionMaxDurationLimits(securedAppSessionMaxDuration);
    }

    private void validateSecuredAppSessionMaxDurationLimits(String securedAppSessionMaxDuration) {
        Duration duration = parseSecuredAppSessionMaxDuration(securedAppSessionMaxDuration);
        if (duration.compareTo(MIN_ALLOWED_SECURED_APP_SESSION_MAX_DURATION) < 0) {
            throw new InvalidDataException(
                    "Client.securedAppSessionMaxDuration.tooShort",
                    durationFormat.format(MIN_ALLOWED_SECURED_APP_SESSION_MAX_DURATION));
        }
        Duration maxDuration = adminConfProvider.getMaxSessionDuration();
        if (duration.compareTo(maxDuration) > 0) {
            throw new InvalidDataException(
                    "Client.securedAppSessionMaxDuration.tooLong",
                    durationFormat.format(maxDuration));
        }
    }

    private Duration parseSecuredAppSessionMaxDuration(String securedAppSessionMaxDuration) {
        try {
            return durationFormat.parse(securedAppSessionMaxDuration);
        } catch (IllegalArgumentException | ArithmeticException e) {
            throw new InvalidDataException("Client.securedAppSessionMaxDuration.invalid", e);
        }
    }

    private void validateAuthHandoverScope(Client client) {
        if (!adminConfProvider.isSsoMode()) {
            return;
        }
        boolean hasAuthHandoverScope = client.getScope().contains(SCOPE_AUTH_HANDOVER);
        boolean isSecuredApp = Client.ClientTypeEnum.SECURED_APP.equals(client.getClientType());
        if (isSecuredApp && !hasAuthHandoverScope) {
            throw new InvalidDataException("Client.authHandoverScope.missing");
        } 
        if (!isSecuredApp && hasAuthHandoverScope) {
            throw new InvalidDataException("Client.authHandoverScope.notAllowed");
        }
    }

    private static void validateClientSecretExportSettings(Client client) {
        ClientSecretExportSettings clientSecretExportSettings = client.getClientSecretExportSettings();
        if (clientSecretExportSettings == null) {
            return;
        }
        if (!NationalIdCodeValidator.isValid(clientSecretExportSettings.getRecipientIdCode())) {
            throw new InvalidDataException("Client.secret.invalidIdCode");
        }
    }

    private void validateIpAddresses(List<String> ipAddresses) {
        for (String ipAddress: ipAddresses) {
            if  (ipAddress.isBlank()) {
                throw new InvalidDataException("Client.tokenRequestAllowedIpAddresses.invalidIp");
            }
            try {
                new IPAddressString(ipAddress).validate();
            } catch (AddressStringException e) {
                throw new InvalidDataException("Client.tokenRequestAllowedIpAddresses.invalidIp");
            }
        }
    }

    private void validateSkipUserConsentClients(List<String> skipUserConsentClientIds, String currentClientId) {
        Set<String> existingClientIds = clientRepository.findAll()
                .stream()
                .map(client -> client.getClientId())
                .collect(Collectors.toUnmodifiableSet());
        if (skipUserConsentClientIds.contains(currentClientId)) {
            throw new InvalidDataException("Client.skipUserConsent.clients.invalid");
        }
        for (String skipUserConsentClientId : skipUserConsentClientIds) {
            if (!existingClientIds.contains(skipUserConsentClientId)) {
                throw new InvalidDataException("Client.skipUserConsent.clients.missing");
            }
        }
    }

    private void validateName(Client client) {
        var clientName = client.getClientName();
        var clientShortName = client.getClientShortName();

        if (clientName == null || StringUtils.isBlank(clientName.getEt())) {
            throw new InvalidDataException("Client.sso.clientName");
        }
        if (clientShortName == null || StringUtils.isBlank(clientShortName.getEt())) {
            throw new InvalidDataException("Client.sso.clientShortName");
        }

        validateFullName(clientName.getEt());
        validateFullName(clientName.getEn());
        validateFullName(clientName.getRu());

        validateShortName(clientShortName.getEt());
        validateShortName(clientShortName.getEn());
        validateShortName(clientShortName.getRu());

    }

    private void validateFullName(String name) {
        if (name == null) {
            return;
        }
        if (name.length() > adminConfProvider.getMaxNameLength()) {
            throw new InvalidDataException("Client.name.tooLong", adminConfProvider.getMaxNameLength());
        }
    }

    private void validateShortName(String shortName) {
        if (shortName == null) {
            return;
        }
        if (containsNonUcs2Characters(shortName)) {
            throw new InvalidDataException("Client.shortName.forbiddenCharacters");
        }
        if (shortName.length() > adminConfProvider.getMaxShortNameLength()) {
            throw new InvalidDataException("Client.shortName.tooLong", adminConfProvider.getMaxShortNameLength());
        }
    }

    private boolean containsNonUcs2Characters(String str) {
        for (int i = 0; i < str.length(); i++) {
            if (! Character.isBmpCodePoint(str.charAt(i)) || Character.isSurrogate(str.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private void validateScopes(Client client) {
        if (CollectionUtils.isEmpty(client.getScope())) {
            throw new InvalidDataException("Client.scope.missing");
        }
    }

    private void validateRedirectUris(Client client) {
        validateBackchannelLogoutUri(client);
        validatePostLogoutRedirectUris(client);
        client.getRedirectUris().forEach(uri -> validateUri(uri, "Client.redirectUri.missing"));
    }

    private void validateBackchannelLogoutUri(Client client) {
        if (adminConfProvider.isSsoMode()) {
            validateUri(client.getBackchannelLogoutUri(), "Client.backchannelUri.missing");
        } else {
            if (StringUtils.isNotBlank(client.getBackchannelLogoutUri())) {
                throw new IllegalStateException("Backchannel logout uri must not be set in TARA mode");
            }
        }
    }

    private void validatePostLogoutRedirectUris(Client client) {
        if (adminConfProvider.isSsoMode()) {
            List<String> postLogoutRedirectUris = client.getPostLogoutRedirectUris();
            if (postLogoutRedirectUris == null || postLogoutRedirectUris.isEmpty()) {
                throw new InvalidDataException("Client.postLogoutRedirectUri.missing");
            }
            postLogoutRedirectUris.forEach(uri -> validateUri(uri, "Client.postLogoutRedirectUri.missing"));

        } else {
            if (!CollectionUtils.isEmpty(client.getPostLogoutRedirectUris())) {
                throw new IllegalStateException("Post logout redirect uris must not be set in TARA mode");
            }
        }
    }

    private void validateUri(String uri, String errMsg) {
        try {
            URL url = new URL(uri);
            String protocol = url.getProtocol();
            String userInfo = url.getUserInfo();
            String fragment = url.toURI().getRawFragment();
            if (userInfo != null || !protocol.equals("https") || fragment != null) {
                throw new InvalidDataException(errMsg);
            }
        } catch (URISyntaxException | MalformedURLException ex) {
            throw new InvalidDataException(errMsg);
        }
    }

    private void validateEidasRequesterId(Client client) {
        if (adminConfProvider.isSsoMode()) {
            if (StringUtils.isNotBlank(client.getEidasRequesterId())) {
                throw new IllegalStateException("eIDAS RequesterID must not be set in SSO mode");
            }
        } else {
            if (StringUtils.isBlank(client.getEidasRequesterId())) {
                throw new InvalidDataException("Client.eidasRequesterId.missing");
            }
            validateClientWithEidasRequesterIdDoesNotExist(client);
        }
    }

    /*
        Given database field has a unique constraint thus this check should not be necessary,
        but catching that exception during insertion is a problem with @Transactional function.
        TODO: catch the exception during saving and throw "Client.eidasRequesterId.exists" from there.
     */
    private void validateClientWithEidasRequesterIdDoesNotExist(Client client) {
        ee.ria.tara.repository.model.Client existingClientWithEidasRequesterId = clientRepository
                .findByEidasRequesterId(client.getEidasRequesterId());
        if (existingClientWithEidasRequesterId != null &&
                !StringUtils.equals(existingClientWithEidasRequesterId.getClientId(), client.getClientId())) {
            throw new InvalidDataException("Client.eidasRequesterId.exists");
        }
    }
    private void validateLogo(byte[] logo) {
        if (adminConfProvider.isSsoMode()) {
            if (logo != null && logo.length > LOGO_ALLOWED_MAX_SIZE_IN_BYTES) {
                throw new InvalidDataException("Client.logo.tooLarge");
            }
        } else {
            if (logo != null) {
                throw new IllegalStateException("Client logo must not be set in TARA mode");
            }
        }
    }

    private void validatePaasukeQueryParameters(Client client) {
        List<String> scope = client.getScope();
        boolean containsRepresenteeScope = scope.contains(SCOPE_REPRESENTEE) || scope.contains(SCOPE_REPRESENTEE_LIST);
        if (adminConfProvider.isSsoMode()) {
            if (containsRepresenteeScope && (client.getPaasukeParameters() == null || !client.getPaasukeParameters().matches(VALID_PAASUKE_PARAMS_PATTERN))) {
                throw new InvalidDataException("Client.paasukeParameters.invalid");
            } else if (!containsRepresenteeScope && client.getPaasukeParameters() != null) {
                throw new IllegalStateException("Paasuke parameters must not be set without representee.* or representee_list scope");
            }
        } else if (StringUtils.isNotBlank(client.getPaasukeParameters())) {
            throw new IllegalStateException("Paasuke parameters must not be set in TARA mode");
        }

    }

    /*
        The TARA login service sends the client's wallet-relying party registration certificate to the EUDI wallet
        verifier with every EUDI wallet authentication request of the client, and the verifier passes it on to the
        wallet. The verifier refuses a request without a registration certificate, so a client with the eudi scope
        cannot use the method without one. Only the JWS compact form and the protected header type are checked here;
        the verifier checks the signature with the signer certificate in the header. Whitespace around the
        certificate, such as the line break of a pasted value, is ignored; ClientMapper stores the certificate without
        it. GovSSO clients have no eudi scope.
     */
    private void validateEudiSettings(Client client) {
        if (adminConfProvider.isSsoMode() || !client.getScope().contains(SCOPE_EUDI)) {
            return;
        }
        ClientEudiSettings eudiSettings = client.getEudiSettings();
        String registrationCertificate =
                eudiSettings != null ? StringUtils.trimToNull(eudiSettings.getRegistrationCertificate()) : null;
        if (registrationCertificate == null) {
            throw new InvalidDataException("Client.eudiSettings.registrationCertificate.missing");
        }
        if (!isRegistrationCertificateJws(registrationCertificate)) {
            throw new InvalidDataException("Client.eudiSettings.registrationCertificate.invalid");
        }
    }

    private static boolean isRegistrationCertificateJws(String registrationCertificate) {
        if (!JWS_COMPACT_SERIALIZATION_PATTERN.matcher(registrationCertificate).matches()) {
            return false;
        }
        String encodedProtectedHeader = registrationCertificate.substring(0, registrationCertificate.indexOf('.'));
        try {
            JsonNode protectedHeader = JSON_MAPPER.readTree(Base64.getUrlDecoder().decode(encodedProtectedHeader));
            JsonNode type = protectedHeader.get("typ");
            return type != null && type.isString()
                    && REGISTRATION_CERTIFICATE_JWS_TYPE.equalsIgnoreCase(type.stringValue());
        } catch (IllegalArgumentException | JacksonException e) {
            return false;
        }
    }

    private void validateAccessTokenJwtEnabled(Client client) {
        if (!adminConfProvider.isSsoMode() && client.getAccessTokenJwtEnabled()) {
            throw new IllegalStateException("Access token JWT enabled must not be set to true in TARA mode");
        }
    }

    private void validateAccessTokenAudienceUris(Client client) {
        if (adminConfProvider.isSsoMode()) {
            if (client.getAccessTokenJwtEnabled()) {
                if (CollectionUtils.isEmpty(client.getAccessTokenAudienceUris())) {
                    throw new InvalidDataException("Client.accessTokenAudienceUri.missing");
                }
                client.getAccessTokenAudienceUris().forEach(uri -> validateUri(uri, "Client.accessTokenAudienceUri.missing"));
            } else if (!CollectionUtils.isEmpty(client.getAccessTokenAudienceUris())) {
                throw new IllegalStateException("Access token audience uris must not be set if access token JWT strategy is not enabled");
            }
        } else {
            if (!CollectionUtils.isEmpty(client.getAccessTokenAudienceUris())) {
                throw new IllegalStateException("JWT service uris must not be set in TARA mode");
            }
        }
    }

    private void validateAccessTokenLifespan(Client client) {
        if (client.getAccessTokenLifespan() == null) {
            return;
        }
        if (!adminConfProvider.isSsoMode()) {
            throw new IllegalStateException("JWT access token lifespan must not be set in TARA mode");
        }
        if (!client.getAccessTokenJwtEnabled()) {
            throw new IllegalStateException("JWT access token lifespan must not be set if access token JWT strategy is not enabled");
        }
        validateAccessTokenLifespanLimits(client.getAccessTokenLifespan());
    }

    private void validateAccessTokenLifespanLimits(String accessTokenLifespan) {
        Duration duration = durationFormat.parse(accessTokenLifespan);

        if (duration.compareTo(MIN_ALLOWED_ACCESS_TOKEN_LIFESPAN) < 0) {
            throw new InvalidDataException(
                    "Client.accessTokenLifespan.tooShort",
                    durationFormat.format(MIN_ALLOWED_ACCESS_TOKEN_LIFESPAN));
        }

        Duration maxDuration = adminConfProvider.getMaxAccessTokenLifespan();
        if (duration.compareTo(maxDuration) > 0) {
            throw new InvalidDataException(
                    "Client.accessTokenLifespan.tooLong",
                    durationFormat.format(maxDuration));
        }
    }

    private void validateSessionLifespan(Client client) {
        String sessionLifespan = client.getSessionLifespan();
        if (!adminConfProvider.isSsoMode()) {
            if (sessionLifespan != null) {
                throw new IllegalStateException("Session lifespan must not be set in TARA mode");
            }
            return;
        }
        if (Client.ClientTypeEnum.SECURED_APP.equals(client.getClientType())) {
            if (sessionLifespan == null) {
                throw new InvalidDataException("Client.sessionLifespan.missing");
            }
            validateSessionLifespanLimits(sessionLifespan);
        } else {
            if (sessionLifespan != null) {
                throw new IllegalStateException("Session lifespan must not be set for non-SECURED_APP client type");
            }
        }
    }

    private void validateSessionLifespanLimits(String sessionLifespan) {
        Duration duration = durationFormat.parse(sessionLifespan);
        if (duration.compareTo(MIN_ALLOWED_SESSION_LIFESPAN) < 0) {
            throw new InvalidDataException(
                    "Client.sessionLifespan.tooShort",
                    durationFormat.format(MIN_ALLOWED_SESSION_LIFESPAN));
        }
        Duration maxDuration = adminConfProvider.getMaxSessionDuration();
        if (duration.compareTo(maxDuration) > 0) {
            throw new InvalidDataException(
                    "Client.sessionLifespan.tooLong",
                    durationFormat.format(maxDuration));
        }
    }
}
