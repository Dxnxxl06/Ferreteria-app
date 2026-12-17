package com.bkseducate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class FerreteriaApiTests {

    private static final String PASSWORD = "Clave12345";
    private static final RequestPostProcessor ADMIN = httpBasic("admin@ferreteria.local", "Admin12345!");

    @Autowired
    MockMvc mvc;

    // ---------- helpers ----------

    private String register(String email) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Cliente\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CLIENT"));
        return email;
    }

    private String uniqueEmail() {
        return "u" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
    }

    private String createTool(String price) throws Exception {
        String body = mvc.perform(post("/api/tools").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Taladro\",\"type\":\"electrica\",\"pricePerDay\":%s}".formatted(price)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String rent(String email, String toolId, int days) throws Exception {
        String body = mvc.perform(post("/api/rentals").with(httpBasic(email, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"toolId\":\"%s\",\"returnDate\":\"%s\"}".formatted(toolId, LocalDate.now().plusDays(days))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    // ---------- seguridad y validación ----------

    @Test
    void sinCredencialesDevuelve401() throws Exception {
        mvc.perform(get("/api/tools")).andExpect(status().isUnauthorized());
    }

    @Test
    void registroConCorreoRepetidoDevuelve409() throws Exception {
        String email = register(uniqueEmail());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Otro\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isConflict());
    }

    @Test
    void registroConDatosInvalidosDevuelve400ConDetalle() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\",\"email\":\"no-es-correo\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void clienteNoPuedeCrearHerramientas() throws Exception {
        String email = register(uniqueEmail());
        mvc.perform(post("/api/tools").with(httpBasic(email, PASSWORD)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Sierra\",\"pricePerDay\":10}"))
                .andExpect(status().isForbidden());
    }

    // ---------- reglas de negocio ----------

    @Test
    void flujoCompletoDeAlquilerPagoDanoYDevolucion() throws Exception {
        String client = register(uniqueEmail());
        String toolId = createTool("20000.00");

        // 3 días × 20.000 = 60.000
        String rentalId = rent(client, toolId, 3);
        mvc.perform(get("/api/rentals/" + rentalId).with(httpBasic(client, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rentalAmount").value(60000.00))
                .andExpect(jsonPath("$.balance").value(60000.00));
        mvc.perform(get("/api/tools/" + toolId).with(ADMIN)).andExpect(jsonPath("$.status").value("RENTED"));

        // pago por encima del saldo: rechazado
        mvc.perform(post("/api/rentals/" + rentalId + "/payments").with(httpBasic(client, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":99999,\"method\":\"CASH\"}"))
                .andExpect(status().isConflict());

        // pago parcial
        mvc.perform(post("/api/rentals/" + rentalId + "/payments").with(httpBasic(client, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":40000,\"method\":\"TRANSFER\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/rentals/" + rentalId).with(httpBasic(client, PASSWORD)))
                .andExpect(jsonPath("$.paid").value(40000.00))
                .andExpect(jsonPath("$.balance").value(20000.00));

        // daño: suma al saldo y deja la herramienta en mantenimiento
        mvc.perform(post("/api/rentals/" + rentalId + "/damages").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Broca rota\",\"cost\":15000}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/rentals/" + rentalId).with(ADMIN))
                .andExpect(jsonPath("$.damageCharges").value(15000.00))
                .andExpect(jsonPath("$.balance").value(35000.00));
        mvc.perform(get("/api/tools/" + toolId).with(ADMIN)).andExpect(jsonPath("$.status").value("MAINTENANCE"));

        // devolución: el alquiler se cierra y la herramienta sigue en mantenimiento
        mvc.perform(post("/api/rentals/" + rentalId + "/return").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rentalStatus").value("RETURNED"));
        mvc.perform(post("/api/rentals/" + rentalId + "/return").with(ADMIN)).andExpect(status().isConflict());
        mvc.perform(get("/api/tools/" + toolId).with(ADMIN)).andExpect(jsonPath("$.status").value("MAINTENANCE"));
    }

    @Test
    void herramientaAlquiladaNoSePuedeAlquilarDeNuevoYSeLiberaAlDevolver() throws Exception {
        String first = register(uniqueEmail());
        String second = register(uniqueEmail());
        String toolId = createTool("5000.00");

        String rentalId = rent(first, toolId, 2);
        mvc.perform(post("/api/rentals").with(httpBasic(second, PASSWORD)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"toolId\":\"%s\",\"returnDate\":\"%s\"}".formatted(toolId, LocalDate.now().plusDays(2))))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/rentals/" + rentalId + "/return").with(ADMIN)).andExpect(status().isOk());
        mvc.perform(get("/api/tools/" + toolId).with(ADMIN)).andExpect(jsonPath("$.status").value("AVAILABLE"));
        rent(second, toolId, 1);
    }

    @Test
    void unClienteNoVeAlquileresDeOtro() throws Exception {
        String owner = register(uniqueEmail());
        String other = register(uniqueEmail());
        String rentalId = rent(owner, createTool("1000.00"), 1);

        mvc.perform(get("/api/rentals/" + rentalId).with(httpBasic(other, PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/rentals").with(httpBasic(other, PASSWORD)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void fechaDeDevolucionPasadaEsRechazada() throws Exception {
        String client = register(uniqueEmail());
        String toolId = createTool("1000.00");
        mvc.perform(post("/api/rentals").with(httpBasic(client, PASSWORD)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"toolId\":\"%s\",\"returnDate\":\"%s\"}".formatted(toolId, LocalDate.now())))
                .andExpect(status().isConflict());
    }
}
