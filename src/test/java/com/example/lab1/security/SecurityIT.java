package com.example.lab1.security;

import com.example.lab1.AbstractDatabaseIT;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.PlainHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WithAnonymousUser
@TestPropertySource(properties = {
        "application.security.api-keys.intergalactic-committee.key-sha256=91c582005df797145d5bcfe9bafd905d1bd733d9c4317fd6c6bcfbab9102c196",
        "application.security.api-keys.intergalactic-committee.roles=COMMITTEE"
})
@DisplayName("Security End-to-End Integration Tests (JWT + JWKS WireMock + API Key)")
class SecurityIT extends AbstractDatabaseIT {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    @DisplayName("ADMIN JWT creates, reads, and deletes product and reads report")
    void adminJwtFullFlow() throws Exception {
        String adminToken = DevTokens.token(List.of("ADMIN"), "admin@cosmocats.space");
        String uniqueName = "Galaxy Laser " + UUID.randomUUID();
        String body = """
                {
                  "name": "%s",
                  "price": 49.99,
                  "description": "High-power cat pointer",
                  "category": "Toys"
                }
                """.formatted(uniqueName);

        MvcResult created = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(uniqueName))
                .andReturn();

        String id = jsonMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/products/" + id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(uniqueName));

        mockMvc.perform(get("/api/reports/top-selling")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/products/" + id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("COSMO_CAT JWT can read products but gets 403 RFC 9457 on admin or committee endpoints")
    void cosmoCatRolePermissions() throws Exception {
        String catToken = DevTokens.token(List.of("COSMO_CAT"), "luna@moon.space");

        mockMvc.perform(get("/api/products")
                        .header("Authorization", "Bearer " + catToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + catToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Star Treat", "price": 5.00, "description": "d", "category": "Food"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://cosmo-cats.market/errors/forbidden"));

        mockMvc.perform(get("/api/reports/top-selling")
                        .header("Authorization", "Bearer " + catToken))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    @DisplayName("Rejects missing, expired, missing-exp, wrong-issuer, wrong-audience, untrusted-key, alg:none, and HS256 JWTs with 401")
    void rejectsInvalidJwts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", startsWith("Bearer")))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        PrivateKey devKey = DevTokens.devPrivateKey();
        String expired = DevTokens.sign(
                DevTokens.claims(List.of("ADMIN"), "a@b.c")
                        .expirationTime(Date.from(Instant.now().minusSeconds(60)))
                        .build(),
                devKey);
        String withoutExp = DevTokens.sign(
                DevTokens.claims(List.of("ADMIN"), "a@b.c")
                        .expirationTime(null)
                        .build(),
                devKey);
        String wrongIssuer = DevTokens.sign(
                DevTokens.claims(List.of("ADMIN"), "a@b.c")
                        .issuer("https://evil.example")
                        .build(),
                devKey);
        String wrongAudience = DevTokens.sign(
                DevTokens.claims(List.of("ADMIN"), "a@b.c")
                        .audience("other-service")
                        .build(),
                devKey);

        PrivateKey foreignKey = new RSAKeyGenerator(2048).keyID("foreign").generate().toPrivateKey();
        String foreignSigned = DevTokens.sign(DevTokens.claims(List.of("ADMIN"), "a@b.c").build(), foreignKey);

        String unsignedAlgNone = new PlainJWT(
                new PlainHeader.Builder().build(),
                DevTokens.claims(List.of("ADMIN"), "a@b.c").build()).serialize();

        String hs256Token = signHs256(DevTokens.claims(List.of("ADMIN"), "a@b.c").build());

        for (String badToken : List.of(
                expired, withoutExp, wrongIssuer, wrongAudience, foreignSigned, unsignedAlgNone, hs256Token)) {
            mockMvc.perform(get("/api/products")
                            .header("Authorization", "Bearer " + badToken))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        }
    }

    @Test
    @DisplayName("Committee API key can access reports but gets 403 on admin product creation; bad or dual auth gets 401")
    void apiKeyEndToEnd() throws Exception {
        mockMvc.perform(get("/api/reports/top-selling")
                        .header("X-API-Key", "committee-local-key"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/products")
                        .header("X-API-Key", "committee-local-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Comet Box", "price": 12.00, "description": "d", "category": "Toys"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/api/reports/top-selling")
                        .header("X-API-Key", "invalid-key"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/reports/top-selling")
                        .header("X-API-Key", "committee-local-key")
                        .header("Authorization", "Bearer " + DevTokens.token(List.of("ADMIN"), "a@b.c")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Browser /account redirects unauthenticated user to GitHub login")
    void accountRedirectsToGitHub() throws Exception {
        mockMvc.perform(get("/account"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/oauth2/authorization/github")));
    }

    private static String signHs256(JWTClaimsSet claims) throws JOSEException {
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }
}
