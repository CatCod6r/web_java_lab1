package com.example.lab1.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Generates signed RS256 development JWT tokens matching {@code scripts/wiremock/__files/jwks.json}.
 */
public final class DevTokens {

    public static final String ISSUER = "http://localhost:8090";
    public static final String AUDIENCE = "cosmo-cats-marketplace";
    public static final String KEY_ID = "cosmo-cats-dev-key";

    private static final Path DEV_PRIVATE_KEY = Path.of("scripts/security/dev-private-key.pem");
    private static final Duration LIFETIME = Duration.ofHours(1);

    private DevTokens() {
    }

    public static void main(String[] args) {
        System.out.println(token(List.of(args[0].split(",")), args[1]));
    }

    public static String token(List<String> roles, String email) {
        return sign(claims(roles, email).build(), devPrivateKey());
    }

    public static JWTClaimsSet.Builder claims(List<String> roles, String email) {
        Instant now = Instant.now();
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .subject("test-subject-" + UUID.randomUUID())
                .issueTime(Date.from(now))
                .notBeforeTime(Date.from(now.minusSeconds(5)))
                .expirationTime(Date.from(now.plus(LIFETIME)))
                .claim("roles", roles);
        if (email != null) {
            builder.claim("email", email);
        }
        return builder;
    }

    public static String sign(JWTClaimsSet claims, PrivateKey privateKey) {
        try {
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KEY_ID).build(),
                    claims);
            jwt.sign(new RSASSASigner(privateKey));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Failed to sign dev JWT", e);
        }
    }

    public static PrivateKey devPrivateKey() {
        try {
            String pem = Files.readString(DEV_PRIVATE_KEY)
                    .replace("-----BEGIN PRIVATE KEY-----", "")
                    .replace("-----END PRIVATE KEY-----", "")
                    .replaceAll("\\s+", "");
            byte[] der = Base64.getDecoder().decode(pem);
            return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read dev private key at " + DEV_PRIVATE_KEY, e);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot parse dev private key", e);
        }
    }
}
