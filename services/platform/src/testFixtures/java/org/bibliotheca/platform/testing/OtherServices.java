package org.bibliotheca.platform.testing;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.function.Function;

/**
 * Every other service, as one local web server: auth's key set and service tokens, and whatever a
 * test says the rest answer. A call it was not told about is a 404.
 */
public final class OtherServices {

  public record Reply(int status, String json) {}

  private static final String SERVICE_TOKEN = "a-service-token";
  private static final RSAKey KEY;
  private static final HttpServer SERVER;
  private static final Map<String, Function<String, Reply>> ANSWERS = new ConcurrentHashMap<>();
  private static final List<String> CALLS = new CopyOnWriteArrayList<>();

  static {
    try {
      KEY = new RSAKeyGenerator(2048).keyID("test").generate();
      SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    } catch (Exception e) {
      throw new ExceptionInInitializerError(e);
    }
    SERVER.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
    SERVER.createContext("/", OtherServices::answer);
    SERVER.start();
  }

  private OtherServices() {}

  public static String url() {
    return "http://127.0.0.1:" + SERVER.getAddress().getPort();
  }

  /**
   * @param call such as {@code GET /v1/internal/books/0190…}
   */
  public static void answer(String call, int status, String json) {
    ANSWERS.put(call, body -> new Reply(status, json));
  }

  /** As above, for an answer that depends on the body sent. */
  public static void answer(String call, Function<String, Reply> reply) {
    ANSWERS.put(call, reply);
  }

  public static void forget(String call) {
    ANSWERS.remove(call);
  }

  /** Every call so far, as {@code POST /v1/internal/… {"body": …}}. */
  public static List<String> calls() {
    return CALLS;
  }

  private static void answer(HttpExchange exchange) throws IOException {
    String path = exchange.getRequestURI().getPath();
    String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    Reply reply;
    if (path.equals("/v1/jwks")) {
      reply = new Reply(200, new JWKSet(KEY.toPublicJWK()).toString());
    } else if (path.equals("/v1/internal/service-tokens")) {
      reply = new Reply(200, "{\"access_token\": \"" + SERVICE_TOKEN + "\", \"expires_in\": 60}");
    } else {
      String call = exchange.getRequestMethod() + " " + exchange.getRequestURI();
      CALLS.add(body.isEmpty() ? call : call + " " + body);
      boolean service = path.startsWith("/v1/internal/");
      boolean trusted =
          ("Bearer " + SERVICE_TOKEN)
              .equals(exchange.getRequestHeaders().getFirst("Authorization"));
      reply =
          service && !trusted
              ? new Reply(401, "{}")
              : ANSWERS.getOrDefault(call, b -> new Reply(404, "{}")).apply(body);
    }
    byte[] bytes = (reply.json() == null ? "" : reply.json()).getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().add("Content-Type", "application/json");
    exchange.sendResponseHeaders(reply.status(), bytes.length == 0 ? -1 : bytes.length);
    if (bytes.length > 0) {
      exchange.getResponseBody().write(bytes);
    }
    exchange.close();
  }

  /** A person's token, for the audience {@code test-audience}. */
  public static String token(Person person) {
    return sign(
        new JWTClaimsSet.Builder()
            .subject(person.account().toString())
            .audience("test-audience")
            .expirationTime(new Date(System.currentTimeMillis() + 600_000))
            .claim("roles", person.roles())
            .claim("tenant_id", person.tenant() == null ? null : person.tenant().toString())
            .build());
  }

  /** What auth gives a service that calls another. */
  public static String serviceToken(String from, String to) {
    return sign(
        new JWTClaimsSet.Builder()
            .subject(from)
            .audience(to)
            .expirationTime(new Date(System.currentTimeMillis() + 60_000))
            .build());
  }

  private static String sign(JWTClaimsSet claims) {
    try {
      SignedJWT jwt =
          new SignedJWT(
              new JWSHeader.Builder(JWSAlgorithm.RS256)
                  .keyID("test")
                  .type(JOSEObjectType.JWT)
                  .build(),
              claims);
      jwt.sign(new RSASSASigner(KEY));
      return jwt.serialize();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
