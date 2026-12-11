package br.com.gentegestao.interfaces.rest;

import br.com.gentegestao.domain.shared.ConflictException;
import br.com.gentegestao.domain.shared.DomainValidationException;
import br.com.gentegestao.domain.shared.InvalidReferenceException;
import br.com.gentegestao.domain.shared.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiExceptionHandlerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FakeController())
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @Test
    void validacaoDeDominioVira400ComCampo() throws Exception {
        mvc.perform(get("/fake/invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.errors[0].field").value("email"));
    }

    @Test
    void naoEncontradoVira404() throws Exception {
        mvc.perform(get("/fake/not-found")).andExpect(status().isNotFound());
    }

    @Test
    void conflitoVira409() throws Exception {
        mvc.perform(get("/fake/conflict")).andExpect(status().isConflict());
    }

    @Test
    void referenciaInvalidaVira422() throws Exception {
        mvc.perform(get("/fake/invalid-reference")).andExpect(status().isUnprocessableContent());
    }

    @Test
    void corpoInvalidoVira400ComListaDeCampos() throws Exception {
        mvc.perform(post("/fake/body").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void parametroObrigatorioAusenteVira400() throws Exception {
        mvc.perform(get("/fake/param")).andExpect(status().isBadRequest());
    }

    @RestController
    static class FakeController {

        record Body(@NotBlank String name) {
        }

        @GetMapping("/fake/invalid")
        void invalid() {
            throw new DomainValidationException("email", "formato inválido");
        }

        @GetMapping("/fake/not-found")
        void notFound() {
            throw new NotFoundException("não existe") {
            };
        }

        @GetMapping("/fake/conflict")
        void conflict() {
            throw new ConflictException("duplicado") {
            };
        }

        @GetMapping("/fake/invalid-reference")
        void invalidReference() {
            throw new InvalidReferenceException("referência inexistente") {
            };
        }

        @PostMapping("/fake/body")
        void body(@Valid @RequestBody Body body) {
        }

        @GetMapping("/fake/param")
        void param(@RequestParam String required) {
        }
    }
}
