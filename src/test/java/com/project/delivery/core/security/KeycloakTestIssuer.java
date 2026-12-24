package com.project.delivery.core.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.project.delivery.core.constant.AccountType;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class KeycloakTestIssuer {

    public static final String AUDIENCE = "delivery-api";

    private static final Map<AccountType, String> REALMS = Map.of(
            AccountType.CUSTOMER, "delivery-customer",
            AccountType.SHIPPER, "delivery-shipper",
            AccountType.ADMIN, "delivery-admin"
    );

    private final HttpServer server;
    private final Map<AccountType, RSAKey> keys;
    private boolean stopped;

    private KeycloakTestIssuer(HttpServer server, Map<AccountType, RSAKey> keys) {
        this.server = server;
        this.keys = keys;
    }

    public static KeycloakTestIssuer start() {
        try {
            HttpServer server = HttpServer.create(
                    new InetSocketAddress(InetAddress.getLoopbackAddress(), 0),
                    0
            );
            Map<AccountType, RSAKey> keys = Map.of(
                    AccountType.CUSTOMER, generateKey(),
                    AccountType.SHIPPER, generateKey(),
                    AccountType.ADMIN, generateKey()
            );
            keys.forEach((accountType, key) -> publishKey(server, accountType, key));
            server.start();
            return new KeycloakTestIssuer(server, keys);
        } catch (IOException exception) {
            throw new IllegalStateException("Test issuer could not start", exception);
        }
    }

    public void stop() {
        if (!stopped) {
            stopped = true;
            server.stop(0);
        }
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public String issuer(AccountType accountType) {
        return baseUrl() + "/realms/" + REALMS.get(accountType);
    }

    public Map<AccountType, String> realms() {
        return REALMS;
    }

    public String accessToken(AccountType accountType, long accountId, String... roles) {
        return sign(accountType, claims(accountType, accountId, roles).build());
    }

    public JWTClaimsSet.Builder claims(AccountType accountType, long accountId, String... roles) {
        Instant now = Instant.now();

        return new JWTClaimsSet.Builder()
                .issuer(issuer(accountType))
                .subject(UUID.randomUUID().toString())
                .audience(AUDIENCE)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(300)))
                .claim("account_id", accountId)
                .claim("realm_access", Map.of("roles", List.of(roles)));
    }

    public String sign(AccountType keyOwner, JWTClaimsSet claims) {
        try {
            RSAKey key = keys.get(keyOwner);
            SignedJWT token = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256)
                            .type(JOSEObjectType.JWT)
                            .keyID(key.getKeyID())
                            .build(),
                    claims
            );
            token.sign(new RSASSASigner(key));
            return token.serialize();
        } catch (JOSEException exception) {
            throw new IllegalStateException("Test token could not be signed", exception);
        }
    }

    private static RSAKey generateKey() {
        try {
            return new RSAKeyGenerator(2048)
                    .keyID(UUID.randomUUID().toString())
                    .generate();
        } catch (JOSEException exception) {
            throw new IllegalStateException("Test key could not be generated", exception);
        }
    }

    private static void publishKey(HttpServer server, AccountType accountType, RSAKey key) {
        byte[] body = new JWKSet(key.toPublicJWK())
                .toString()
                .getBytes(StandardCharsets.UTF_8);

        server.createContext(
                "/realms/" + REALMS.get(accountType) + "/protocol/openid-connect/certs",
                exchange -> {
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                    exchange.close();
                }
        );
    }
}
