package com.cbchp.golden;

import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared helpers. Tokens are the development defaults from application.yml. */
public final class TestData {

    public static final String TENANT = "cbchp";
    public static final String ADMIN = "Bearer dev-admin-token";
    public static final String ALVAREZ = "Bearer dev-cm-alvarez";
    public static final String GOMEZ = "Bearer dev-cm-gomez";

    private TestData() {
    }

    public static String file(String name) throws Exception {
        return Files.readString(Path.of("data", name));
    }

    public static void ingestAll(MockMvc mvc) throws Exception {
        for (int page = 1; page <= 3; page++) {
            ingestMembers(mvc, file("members_page_" + page + ".json"));
        }
        mvc.perform(post("/v1/ingest/claims").header("Authorization", ADMIN)
                        .contentType("application/json").content(file("recent_claims.json")))
                .andExpect(status().isOk());
    }

    public static void ingestMembers(MockMvc mvc, String body) throws Exception {
        mvc.perform(post("/v1/ingest/members").header("Authorization", ADMIN)
                        .contentType("application/json").content(body))
                .andExpect(status().isOk());
    }
}
