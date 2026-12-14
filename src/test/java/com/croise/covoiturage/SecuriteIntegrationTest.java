package com.croise.covoiturage;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@SpringBootTest
@AutoConfigureMockMvc
public class SecuriteIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void endpointProtege_sansToken_doitRenvoyer401() throws Exception {
        mockMvc.perform(get("/api/conducteurs"))
                .andExpect(status().isUnauthorized());
    }
}
