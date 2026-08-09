package com.findmejob.security;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Collections;

/**
 * Verifies Google "Sign in with Google" ID tokens server-side (signature, issuer, audience,
 * expiry) rather than trusting whatever the client claims - the frontend only ever sees an
 * opaque token, never a parsed identity, so a forged request can't fake a login.
 */
@Slf4j
@Component
public class GoogleTokenVerifier {

    private final GoogleIdTokenVerifier verifier;

    public GoogleTokenVerifier(@Value("${app.google.client-id}") String clientId) {
        if (clientId == null || clientId.isBlank()) {
            log.warn("app.google.client-id is not set - Google sign-in will reject every token");
        } else {
            log.info("Google sign-in configured for client id ending in ...{}",
                    clientId.length() > 8 ? clientId.substring(clientId.length() - 8) : clientId);
        }
        this.verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(Collections.singletonList(clientId))
                .build();
    }

    public GoogleIdToken.Payload verify(String idTokenString) {
        GoogleIdToken idToken;
        try {
            idToken = verifier.verify(idTokenString);
        } catch (Exception e) {
            log.warn("Google ID token verification threw an exception", e);
            throw new IllegalArgumentException("Invalid Google sign-in token", e);
        }
        if (idToken == null) {
            log.warn("Google ID token verification returned null (signature/issuer/audience/expiry check failed)");
            throw new IllegalArgumentException("Invalid Google sign-in token");
        }
        return idToken.getPayload();
    }
}
