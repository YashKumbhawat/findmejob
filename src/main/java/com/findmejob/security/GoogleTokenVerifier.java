package com.findmejob.security;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Collections;

/**
 * Verifies Google "Sign in with Google" ID tokens server-side (signature, issuer, audience,
 * expiry) rather than trusting whatever the client claims - the frontend only ever sees an
 * opaque token, never a parsed identity, so a forged request can't fake a login.
 */
@Component
public class GoogleTokenVerifier {

    private final GoogleIdTokenVerifier verifier;

    public GoogleTokenVerifier(@Value("${app.google.client-id}") String clientId) {
        this.verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(Collections.singletonList(clientId))
                .build();
    }

    public GoogleIdToken.Payload verify(String idTokenString) {
        GoogleIdToken idToken;
        try {
            idToken = verifier.verify(idTokenString);
        } catch (Exception e) {
            // The underlying JWT parser throws its own exceptions for a malformed token
            // string - including its own IllegalArgumentException with no message - so
            // every failure path is normalized here to one clear message, regardless of
            // exception type.
            throw new IllegalArgumentException("Invalid Google sign-in token", e);
        }
        if (idToken == null) {
            throw new IllegalArgumentException("Invalid Google sign-in token");
        }
        return idToken.getPayload();
    }
}
