package com.equipe404.rotaviva.infra.configuration;

import com.equipe404.rotaviva.support.AuthenticatedMockMvcConfig;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticatedMockMvcConfig.class)
class OpenApiDocsTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void exposesVersionedContract() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Rota Viva API"))
                .andExpect(jsonPath("$.info.version").value("1.8.0"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/coordinators/login'].post.operationId").value("loginCoordinator"))
                .andExpect(jsonPath("$.paths['/api/v1/coordinators/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/coordinators'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/coordinators/me'].get.parameters").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/stock-movements'].post.parameters.length()").value(1))
                .andExpect(jsonPath("$.paths['/api/v1/coordinators'].post.operationId").value("createCoordinator"))
                .andExpect(jsonPath("$.paths['/api/v1/coordinators/{id}'].put.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/centers'].post.operationId").value("createCenter"))
                .andExpect(jsonPath("$.paths['/api/v1/centers/{id}'].delete").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/inventory'].get.operationId").value("listInventory"))
                .andExpect(jsonPath("$.paths['/api/v1/stock-movements'].post.operationId").value("createStockMovement"))
                .andExpect(jsonPath("$.paths['/api/v1/stock-movements'].post.parameters[?(@.name == 'Idempotency-Key')].required")
                        .value(true))
                .andExpect(jsonPath("$.paths['/api/v1/stock-movements'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/needs'].post.operationId").value("createNeed"))
                .andExpect(jsonPath("$.paths['/api/v1/needs/{id}'].put.operationId").value("updateNeed"))
                .andExpect(jsonPath("$.paths['/api/v1/needs/{id}'].delete").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/transfer-suggestions'].post.operationId").value("suggestTransfers"))
                .andExpect(jsonPath("$.paths['/api/v1/transfers'].post.operationId").value("createTransfer"))
                .andExpect(jsonPath("$.paths['/api/v1/transfers/{id}'].get.operationId").value("getTransfer"))
                .andExpect(jsonPath("$.paths['/api/v1/transfers/{id}'].delete").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/transfers/{id}/approve'].post.operationId").value("approveTransfer"))
                .andExpect(jsonPath("$.paths['/api/v1/transfers/{id}/reject'].post.operationId").value("rejectTransfer"))
                .andExpect(jsonPath("$.paths['/api/v1/transfers/{id}/cancel'].post.operationId").value("cancelTransfer"))
                .andExpect(jsonPath("$.paths['/api/v1/stock-movements'].get.operationId").value("listStockMovements"))
                .andExpect(jsonPath("$.paths['/api/v1/transfers/{id}/events'].get.operationId").value("listTransferEvents"))
                .andExpect(jsonPath("$.paths['/api/v1/dashboard/summary'].get.operationId").value("getDashboardSummary"))
                .andExpect(jsonPath("$.components.schemas.ApiError").exists());
    }

    @Test
    void servesSwaggerUi() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("swagger-ui")));
    }
}
