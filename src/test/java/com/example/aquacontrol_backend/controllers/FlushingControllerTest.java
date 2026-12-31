
package com.example.aquacontrol_backend.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Integracion con el catalogo QA existente, nunca con la base operacional.
@ActiveProfiles("qa")
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/app_bebederos_qa_v52",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.sql.init.mode=never",
        "aqua.admin.bootstrap.enabled=false"
})
@AutoConfigureMockMvc(addFilters = false)
class FlushingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void debeConsultarFlushingsPorLinea() throws Exception {
        mockMvc.perform(get("/api/v1/flushing")
                        .param("lineaId", "1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").exists());
    }

    @Test
    void cadaFlushingDebeIncluirEnlacesHateoas() throws Exception {
        mockMvc.perform(get("/api/v1/flushing")
                        .param("lineaId", "1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].links").isArray())
                .andExpect(jsonPath("$[0].links[*].rel")
                        .value(hasItems(
                                "self",
                                "linea",
                                "foto",
                                "collection"
                        )));
    }

    @Test
    void enlaceLineaDebeApuntarAlRecursoDeLaLinea() throws Exception {
        mockMvc.perform(get("/api/v1/flushing")
                        .param("lineaId", "1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].links[*].rel")
                        .value(hasItems("linea")))
                .andExpect(jsonPath("$[0].links[*].href")
                        .value(hasItems(
                                containsString("/api/v1/lineas/1")
                        )));
    }
}
