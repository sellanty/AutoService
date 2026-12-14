package ru.autoservice.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("memory")
class AutoServiceApiTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;

    @Test
    void createsCustomerVehicleAndCompletesRepair() throws Exception {
        long customer = createCustomer();
        long vehicle = createVehicle(customer);
        long order = createRepair(vehicle);

        mvc.perform(get("/api/customers/{id}", customer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Иван Петров"));
        mvc.perform(get("/api/vehicles/{id}", vehicle))
                .andExpect(status().isOk()).andExpect(jsonPath("$.brand").value("BMW"));
        mvc.perform(get("/api/repairs/{id}", order))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.allowedStatuses[0]").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.allowedStatuses[1]").value("CANCELLED"));
        mvc.perform(changeStatus(order, "COMPLETED")).andExpect(status().isConflict());
        mvc.perform(post("/api/repairs").contentType(MediaType.APPLICATION_JSON)
                        .content(repairJson(vehicle)))
                .andExpect(status().isConflict());
        mvc.perform(changeStatus(order, "IN_PROGRESS"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(changeStatus(order, "COMPLETED"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        mvc.perform(get("/api/vehicles/{id}/history", vehicle))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$[0].active").value(false))
                .andExpect(jsonPath("$[0].allowedStatuses").isEmpty());
        mvc.perform(get("/api/repairs/revenue"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.revenue").value(8500.0));
        mvc.perform(delete("/api/vehicles/{id}", vehicle)).andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidCustomerAndMalformedRequest() throws Exception {
        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"", "phone":"abc"}
                                """))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").exists());
        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/repairs/1/status").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/repairs").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"vehicleId":1.5,"description":"Замена масла","cost":8500}
                                """))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/repairs/1/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingResourceReturnsNotFound() throws Exception {
        mvc.perform(get("/api/customers/999999999"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("Клиент не найден"));
    }

    @Test
    void deletesVehicleWithoutHistory() throws Exception {
        long vehicle = createVehicle(createCustomer());
        mvc.perform(delete("/api/vehicles/{id}", vehicle)).andExpect(status().isNoContent());
        mvc.perform(get("/api/vehicles/{id}", vehicle)).andExpect(status().isNotFound());
    }

    @Test
    void servesStaticUiAndLists() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("AutoService")));
        mvc.perform(get("/api/customers")).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mvc.perform(get("/api/vehicles")).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mvc.perform(get("/api/repairs")).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
    }

    private long createCustomer() throws Exception {
        return create("/api/customers", """
                {"name":"Иван Петров", "phone":"+79991234567"}
                """);
    }

    private long createVehicle(long customer) throws Exception {
        return create("/api/vehicles", """
                {"customerId":%d,"brand":"BMW","model":"E46","year":2003,"plate":"%s"}
                """.formatted(customer, UUID.randomUUID()));
    }

    private long createRepair(long vehicle) throws Exception {
        return create("/api/repairs", repairJson(vehicle));
    }

    private String repairJson(long vehicle) {
        return """
                {"vehicleId":%d,"description":"Замена масла","cost":8500}
                """.formatted(vehicle);
    }

    private long create(String path, String json) throws Exception {
        var result = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsByteArray()).get("id").asLong();
    }

    private MockHttpServletRequestBuilder changeStatus(long order, String status) {
        return patch("/api/repairs/{id}/status", order).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\"}");
    }
}
