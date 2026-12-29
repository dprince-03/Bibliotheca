package org.bibliotheca.auth.application;

/**
 * The links in auth's emails. The token goes in the fragment (after {@code #}), which browsers
 * never send to a server, so it stays out of web server and proxy logs.
 */
public final class Links {

  private final String webUrl;

  /**
   * @param webUrl the web app, such as {@code https://app.example}, with no trailing slash
   */
  public Links(String webUrl) {
    this.webUrl = webUrl.endsWith("/") ? webUrl.substring(0, webUrl.length() - 1) : webUrl;
  }

  public String verifyEmail(String token) {
    return webUrl + "/verify-email#token=" + token;
  }

  public String resetPassword(String token) {
    return webUrl + "/reset-password#token=" + token;
  }
}
