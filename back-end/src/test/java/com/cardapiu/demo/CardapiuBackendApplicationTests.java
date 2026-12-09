package com.cardapiu.demo;

import com.cardapiu.demo.infra.security.TokenService;
import com.cardapiu.demo.models.Pedido;
import com.cardapiu.demo.models.UserRole;
import com.cardapiu.demo.models.Usuario;
import com.cardapiu.demo.repositories.PedidoRepository;
import com.cardapiu.demo.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class CardapiuBackendApplicationTests {

    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired UsuarioRepository usuarios;
    @Autowired PedidoRepository pedidos;
    @Autowired TokenService tokens;
    private MockMvc mvc;

    @BeforeEach
    void configurarApi() {
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    @Test
    void cadastroPublicoCriaUsuarioComum() throws Exception {
        String login = UUID.randomUUID().toString();
        mvc.perform(post("/auth/register").contentType("application/json")
                        .content("""
                                {"login":"%s","senha":"senha-de-teste"}
                                """.formatted(login)))
                .andExpect(status().isOk());
        assertThat(usuarios.findByLogin(login).getAuthorities())
                .extracting("authority").containsExactly("ROLE_USER");
    }

    @Test
    void pedidosRespeitamPropriedadeEPapeis() throws Exception {
        Usuario cliente = usuario(UserRole.USER);
        Usuario outroCliente = usuario(UserRole.USER);
        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setValorTotal(10.0);
        Long id = pedidos.save(pedido).getId();

        mvc.perform(get("/pedidos/{id}", id).header("Authorization", bearer(outroCliente)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/pedidos/{id}", id).header("Authorization", bearer(cliente)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.cliente").doesNotExist());
        mvc.perform(get("/pedidos/restaurante/1/todos").header("Authorization", bearer(cliente)))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/pedidos/{id}/status", id).header("Authorization", bearer(cliente)))
                .andExpect(status().isForbidden());

        String admin = bearer(usuario(UserRole.ADMIN));
        mvc.perform(patch("/pedidos/{id}/status", id).header("Authorization", admin)
                        .contentType("application/json").content("{\"status\":\"ENTREGUE\"}"))
                .andExpect(status().isConflict());
        mvc.perform(patch("/pedidos/{id}/status", id).header("Authorization", admin)
                        .contentType("application/json").content("{\"status\":\"CONFIRMADO\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMADO"));
    }

    @Test
    void rejeitaQuantidadeInvalidaEEscritaNoCardapioPorUsuarioComum() throws Exception {
        String cliente = bearer(usuario(UserRole.USER));
        mvc.perform(post("/pedidos").header("Authorization", cliente).contentType("application/json")
                        .content("""
                                {"restauranteId":1,"itens":[{"produtoId":1,"quantidade":0}],"tipoEntrega":"ENTREGA"}
                                """))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/produtos/1").header("Authorization", cliente))
                .andExpect(status().isForbidden());
        mvc.perform(post("/categorias").header("Authorization", cliente))
                .andExpect(status().isForbidden());
    }

    private Usuario usuario(UserRole role) {
        Usuario usuario = new Usuario();
        usuario.setLogin(UUID.randomUUID().toString());
        usuario.setRole(role);
        return usuarios.save(usuario);
    }

    private String bearer(Usuario usuario) {
        return "Bearer " + tokens.gerarToken(usuario);
    }
}
