package ee.ria.tara.model;

import java.net.URI;
import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonCreator;
import org.springframework.lang.Nullable;
import java.time.OffsetDateTime;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;


import java.util.*;
import jakarta.annotation.Generated;

/**
 * ClientEudiSettings
 */

@Generated(value = "org.openapitools.codegen.languages.SpringCodegen", comments = "Generator version: 7.15.0")
public class ClientEudiSettings {

  private @Nullable String registrationCertificate;

  public ClientEudiSettings registrationCertificate(@Nullable String registrationCertificate) {
    this.registrationCertificate = registrationCertificate;
    return this;
  }

  /**
   * Wallet-relying party registration certificate of the client (JWS compact serialization, protected header typ rc-wrp+jwt). Sent to the EUDI wallet with every EUDI wallet authentication request of the client.
   * @return registrationCertificate
   */
  @Size(max = 16384) 
  @Schema(name = "registration_certificate", description = "Wallet-relying party registration certificate of the client (JWS compact serialization, protected header typ rc-wrp+jwt). Sent to the EUDI wallet with every EUDI wallet authentication request of the client.", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
  @JsonProperty("registration_certificate")
  public @Nullable String getRegistrationCertificate() {
    return registrationCertificate;
  }

  public void setRegistrationCertificate(@Nullable String registrationCertificate) {
    this.registrationCertificate = registrationCertificate;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    ClientEudiSettings clientEudiSettings = (ClientEudiSettings) o;
    return Objects.equals(this.registrationCertificate, clientEudiSettings.registrationCertificate);
  }

  @Override
  public int hashCode() {
    return Objects.hash(registrationCertificate);
  }

  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder();
    sb.append("class ClientEudiSettings {\n");
    sb.append("    registrationCertificate: ").append(toIndentedString(registrationCertificate)).append("\n");
    sb.append("}");
    return sb.toString();
  }

  /**
   * Convert the given object to string with each line indented by 4 spaces
   * (except the first line).
   */
  private String toIndentedString(Object o) {
    if (o == null) {
      return "null";
    }
    return o.toString().replace("\n", "\n    ");
  }
}

