package org.bibliotheca.platform;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Every error is RFC 9457 problem details with a stable code (docs/API.md). */
class ProblemDetailsTest extends IntegrationTest {

  private String token;

  @BeforeEach
  void signIn() throws Exception {
    token = token(Map.of("sub", Ids.newId().toString(), "aud", "test-audience"));
  }

  @Test
  void aProblemExceptionKeepsItsCodeAndDetail() throws Exception {
    HttpResponse<String> response = get("/v1/loan-limit?member=someone@example.com", token);
    assertThat(response.statusCode()).isEqualTo(422);
    assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
    String body = response.body();
    assertThat((String) JsonPath.read(body, "$.code")).isEqualTo("LOAN_LIMIT_REACHED");
    assertThat((String) JsonPath.read(body, "$.title")).isEqualTo("Loan limit reached");
    assertThat((String) JsonPath.read(body, "$.detail"))
        .isEqualTo("This member already has 5 books on loan.");
    assertThat((String) JsonPath.read(body, "$.instance")).isEqualTo("/v1/loan-limit");
    assertThat(body).doesNotContain("someone@example.com");
  }

  @Test
  void anUnexpectedErrorRevealsNothing() throws Exception {
    HttpResponse<String> response = get("/v1/broken", token);
    assertThat(response.statusCode()).isEqualTo(500);
    assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("INTERNAL_ERROR");
    assertThat(response.body())
        .doesNotContain("someone@example.com")
        .doesNotContain("duplicate key");
  }

  @Test
  void anUnknownPathIsNotFound() throws Exception {
    HttpResponse<String> response = get("/v1/no-such-thing", token);
    assertThat(response.statusCode()).isEqualTo(404);
    assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("NOT_FOUND");
  }

  @Test
  void invalidInputNamesTheFieldButNotTheValue() throws Exception {
    HttpResponse<String> response = postJson("/v1/shelves", "{\"name\": \"   \"}", token);
    assertThat(response.statusCode()).isEqualTo(400);
    assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("VALIDATION_FAILED");
    List<Map<String, String>> errors = JsonPath.read(response.body(), "$.errors");
    assertThat(errors).containsExactly(Map.of("field", "name", "code", "NotBlank"));
  }

  @Test
  void aBrokenQueryIsABadRequest() throws Exception {
    HttpResponse<String> response = get("/v1/loan-limit?member=%F0%28", token);
    assertThat(response.statusCode()).isEqualTo(400);
    assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("BAD_REQUEST");
  }

  @Test
  void unreadableInputIsABadRequest() throws Exception {
    HttpResponse<String> response = postJson("/v1/shelves", "{not json", token);
    assertThat(response.statusCode()).isEqualTo(400);
    assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("BAD_REQUEST");
  }
}
