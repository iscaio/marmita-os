package br.com.marmitaos.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ---------------------------------------------------------------------
    // Auth / segurança
    // ---------------------------------------------------------------------

    @Test
    void requisicaoSemTokenDeveRetornar401ComErroResponse() throws Exception {
        mockMvc.perform(get("/api/marmitas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensagem").isNotEmpty());
    }

    @Test
    void documentacaoSwaggerDeveSerPublicaEContemplarBearerJwt() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.security[0].bearerAuth").exists());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void requisicaoComTokenInvalidoDeveRetornar401() throws Exception {
        mockMvc.perform(get("/api/marmitas").header(HttpHeaders.AUTHORIZATION, "Bearer token-invalido"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void requisicoesSemTokenNosDemaisEndpointsDevemRetornar401() throws Exception {
        mockMvc.perform(get("/api/ingredientes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/receitas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/dieta"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/ia/sugerir"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/dieta").header(HttpHeaders.AUTHORIZATION, "Bearer token-invalido"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void registrarLoginEValidarErrosDeAuth() throws Exception {
        String email = emailUnico();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "Caio", "email", email, "senha", "senha12345"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "Caio", "email", email, "senha", "senha12345"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "", "email", "invalido", "senha", "123"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detalhes").isArray());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{nao-e-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "senha", "senha12345"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "senha", "senha-errada"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("E-mail ou senha inválidos"));
    }

    // ---------------------------------------------------------------------
    // Marmitas
    // ---------------------------------------------------------------------

    @Test
    void fluxoCompletoDeMarmitasEStatusHttp() throws Exception {
        String token = registrarUsuario();

        Map<String, Object> request = Map.of(
                "nome", "  Frango com arroz  ",
                "categoria", "ALMOCO",
                "quantidade", 3,
                "kcal", 520.0,
                "proteina", 42.0,
                "dataPreparo", LocalDate.now().toString(),
                "validadeDias", 5);

        MvcResult criada = mockMvc.perform(post("/api/marmitas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Frango com arroz"))
                .andExpect(jsonPath("$.quantidade").value(3))
                .andReturn();
        long id = idDe(criada);

        mockMvc.perform(get("/api/marmitas").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(get("/api/marmitas/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Frango com arroz"));

        mockMvc.perform(patch("/api/marmitas/" + id + "/incrementar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidade").value(4));

        mockMvc.perform(patch("/api/marmitas/" + id + "/decrementar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidade").value(3));

        mockMvc.perform(put("/api/marmitas/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "Marmita atualizada",
                                "categoria", "JANTAR",
                                "quantidade", 0,
                                "kcal", 400.0,
                                "proteina", 30.0,
                                "dataPreparo", LocalDate.now().toString(),
                                "validadeDias", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Marmita atualizada"))
                .andExpect(jsonPath("$.quantidade").value(0));

        mockMvc.perform(patch("/api/marmitas/" + id + "/decrementar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));

        mockMvc.perform(get("/api/marmitas/999999").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(post("/api/marmitas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "", "categoria", "ALMOCO", "quantidade", -1,
                                "kcal", -10, "proteina", 10, "dataPreparo", "ontem", "validadeDias", 0))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(put("/api/marmitas/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "", "categoria", "", "quantidade", -1, "kcal", -10,
                                "proteina", -1, "dataPreparo", "ontem", "validadeDias", 0))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Isolamento multiusuário: outro usuário recebe 404 no mesmo id.
        String outroToken = registrarUsuario();
        mockMvc.perform(get("/api/marmitas/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/marmitas/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "Tentativa outro usuário", "categoria", "JANTAR", "quantidade", 99,
                                "kcal", 100.0, "proteina", 10.0,
                                "dataPreparo", LocalDate.now().toString(), "validadeDias", 2))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(patch("/api/marmitas/" + id + "/incrementar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/marmitas/" + id + "/decrementar")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/marmitas/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken))
                .andExpect(status().isNotFound());

        // Registro do dono permanece intacto após as tentativas do outro usuário.
        mockMvc.perform(get("/api/marmitas/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Marmita atualizada"))
                .andExpect(jsonPath("$.quantidade").value(0));

        mockMvc.perform(delete("/api/marmitas/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/marmitas/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void errosDeProtocoloDevemRetornarStatusPadronizados() throws Exception {
        String token = registrarUsuario();

        mockMvc.perform(delete("/api/marmitas").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        mockMvc.perform(post("/api/marmitas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("texto"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));

        mockMvc.perform(get("/api/rota-que-nao-existe").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/marmitas/abc").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/error"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ---------------------------------------------------------------------
    // Ingredientes e receitas
    // ---------------------------------------------------------------------

    @Test
    void fluxoDeIngredientesEdicaoIsolamento() throws Exception {
        String token = registrarUsuario();

        MvcResult criado = mockMvc.perform(post("/api/ingredientes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "  Peito de frango ",
                                "categoria", "PROTEINA",
                                "quantidade", 500,
                                "unidade", "g"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Peito de frango"))
                .andReturn();
        long id = idDe(criado);

        mockMvc.perform(get("/api/ingredientes?categoria=PROTEINA")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(put("/api/ingredientes/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "Ovos",
                                "categoria", "PROTEINA",
                                "quantidade", 12,
                                "unidade", "un"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ovos"));

        mockMvc.perform(post("/api/ingredientes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "Sem categoria", "quantidade", 10, "unidade", "g"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detalhes").isArray());

        mockMvc.perform(post("/api/ingredientes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "", "categoria", "PROTEINA", "quantidade", -1, "unidade", "  "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(put("/api/ingredientes/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "", "categoria", "PROTEINA", "quantidade", -5, "unidade", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        String outroToken = registrarUsuario();
        mockMvc.perform(get("/api/ingredientes/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/ingredientes/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "Tentativa outro usuário", "categoria", "VEGETAL",
                                "quantidade", 99, "unidade", "kg"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(delete("/api/ingredientes/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken))
                .andExpect(status().isNotFound());

        // Registro do dono permanece intacto.
        mockMvc.perform(get("/api/ingredientes/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ovos"))
                .andExpect(jsonPath("$.quantidade").value(12));

        mockMvc.perform(delete("/api/ingredientes/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/ingredientes/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void fluxoDeReceitas() throws Exception {
        String token = registrarUsuario();

        MvcResult criada = mockMvc.perform(post("/api/receitas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "Frango grelhado",
                                "ingredientes", List.of(" Peito de frango ", "Arroz"),
                                "kcal", 600.0,
                                "proteina", 50.0,
                                "rendimento", 2,
                                "modoPreparo", " Grelhar e servir. "))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ingredientes[0]").value("Peito de frango"))
                .andExpect(jsonPath("$.ingredientes.length()").value(2))
                .andReturn();
        long id = idDe(criada);

        mockMvc.perform(get("/api/receitas").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(post("/api/receitas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "", "ingredientes", List.of(), "kcal", -1,
                                "proteina", -1, "rendimento", 0, "modoPreparo", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/receitas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "Receita inválida",
                                "ingredientes", List.of("Arroz", "   "), "kcal", 100.0,
                                "proteina", 5.0, "rendimento", 1, "modoPreparo", "Cozinhar"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(put("/api/receitas/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "", "ingredientes", List.of(),
                                "kcal", -1, "proteina", -1, "rendimento", 0, "modoPreparo", ""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        String outroToken = registrarUsuario();
        mockMvc.perform(get("/api/receitas/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/receitas/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "Tentativa outro usuário", "ingredientes", List.of("Arroz"),
                                "kcal", 100.0, "proteina", 5.0, "rendimento", 1,
                                "modoPreparo", "Cozinhar"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(delete("/api/receitas/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + outroToken))
                .andExpect(status().isNotFound());

        // Registro do dono permanece intacto.
        mockMvc.perform(get("/api/receitas/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Frango grelhado"))
                .andExpect(jsonPath("$.ingredientes.length()").value(2));

        mockMvc.perform(delete("/api/receitas/" + id).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    // ---------------------------------------------------------------------
    // Dieta
    // ---------------------------------------------------------------------

    @Test
    void fluxoDePerfilDeDieta() throws Exception {
        String token = registrarUsuario();

        mockMvc.perform(get("/api/dieta").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.objetivo").value("MANUTENCAO"))
                .andExpect(jsonPath("$.caloriasPorRefeicao").value(500.0));

        mockMvc.perform(put("/api/dieta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "  Meu perfil  ",
                                "objetivo", "GANHO",
                                "caloriasDiarias", 2400,
                                "proteinasDiarias", 160,
                                "refeicoesPorDia", 4,
                                "observacoes", " Foco em proteína "))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Meu perfil"))
                .andExpect(jsonPath("$.objetivo").value("GANHO"))
                .andExpect(jsonPath("$.caloriasPorRefeicao").value(600.0));

        mockMvc.perform(put("/api/dieta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "",
                                "objetivo", "GANHO",
                                "caloriasDiarias", 0,
                                "proteinasDiarias", -1,
                                "refeicoesPorDia", 0))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void perfilDeDietaDeveSerIsoladoPorUsuario() throws Exception {
        String tokenA = registrarUsuario();
        String tokenB = registrarUsuario();

        // Usuário A define perfil GANHO.
        mockMvc.perform(put("/api/dieta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "Perfil A",
                                "objetivo", "GANHO",
                                "caloriasDiarias", 3000,
                                "proteinasDiarias", 200,
                                "refeicoesPorDia", 5))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.objetivo").value("GANHO"));

        // Usuário B recebe o perfil padrão (não vê o perfil de A).
        mockMvc.perform(get("/api/dieta").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.objetivo").value("MANUTENCAO"))
                .andExpect(jsonPath("$.caloriasDiarias").value(2000));

        // Usuário B altera o próprio perfil sem afetar o de A.
        mockMvc.perform(put("/api/dieta")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nome", "Perfil B",
                                "objetivo", "DEFINICAO",
                                "caloriasDiarias", 1800,
                                "proteinasDiarias", 140,
                                "refeicoesPorDia", 4))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.objetivo").value("DEFINICAO"));

        mockMvc.perform(get("/api/dieta").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Perfil A"))
                .andExpect(jsonPath("$.objetivo").value("GANHO"))
                .andExpect(jsonPath("$.caloriasDiarias").value(3000));

        mockMvc.perform(get("/api/dieta").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Perfil B"))
                .andExpect(jsonPath("$.objetivo").value("DEFINICAO"));
    }

    // ---------------------------------------------------------------------
    // IA e rate limit
    // ---------------------------------------------------------------------

    @Test
    void sugestaoIaSemCorpoDeveResponder200ComFallbackLocal() throws Exception {
        String token = registrarUsuario();

        mockMvc.perform(post("/api/ia/sugerir").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(post("/api/ia/sugerir")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("preferencia", "a".repeat(501)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rateLimitDeveBloquearSextaChamadaCom429() throws Exception {
        String token = registrarUsuario();

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/ia/sugerir").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/ia/sugerir").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.status").value(429));
    }

    // ---------------------------------------------------------------------
    // CORS
    // ---------------------------------------------------------------------

    @Test
    void preflightCorsDevePermitirOrigemConfiguradaENegarOutra() throws Exception {
        mockMvc.perform(options("/api/marmitas")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));

        mockMvc.perform(options("/api/marmitas")
                        .header(HttpHeaders.ORIGIN, "http://origem-proibida.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private String registrarUsuario() throws Exception {
        String email = emailUnico();
        MvcResult resultado = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", "Usuário Teste", "email", email, "senha", "senha12345"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(resultado.getResponse().getContentAsString()).get("token").asText();
    }

    private String emailUnico() {
        return "usuario-" + UUID.randomUUID() + "@teste.com";
    }

    private String json(Object valor) throws Exception {
        return objectMapper.writeValueAsString(valor);
    }

    private long idDe(MvcResult resultado) throws Exception {
        JsonNode corpo = objectMapper.readTree(resultado.getResponse().getContentAsString());
        long id = corpo.get("id").asLong();
        assertThat(id).isPositive();
        return id;
    }
}
