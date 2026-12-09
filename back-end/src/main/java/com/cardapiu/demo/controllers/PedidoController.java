package com.cardapiu.demo.controllers;

import com.cardapiu.demo.dtos.PedidoRequestDTO;
import com.cardapiu.demo.dtos.PedidoResponseDTO;
import com.cardapiu.demo.dtos.UpdateStatusDTO;
import com.cardapiu.demo.models.Usuario;
import com.cardapiu.demo.services.PedidoService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @PostMapping
    public PedidoResponseDTO criarPedido(@RequestBody @Valid PedidoRequestDTO data,
                                          @AuthenticationPrincipal Usuario cliente) {
        return service.criarPedido(data, cliente);
    }

    @GetMapping("/{id}")
    public PedidoResponseDTO buscarPedido(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        return service.buscarPedidoParaRastreio(id, usuario);
    }

    @PatchMapping("/{id}/status")
    public PedidoResponseDTO atualizarStatus(@PathVariable Long id, @RequestBody @Valid UpdateStatusDTO data) {
        return service.atualizarStatus(id, data);
    }

    @GetMapping("/meus-pedidos/ativos")
    public List<PedidoResponseDTO> listarMeusPedidosAtivos(@AuthenticationPrincipal Usuario cliente) {
        return service.listarPedidosAtivosParaCliente(cliente.getId());
    }

    @GetMapping("/meus-pedidos/todos")
    public List<PedidoResponseDTO> listarTodosMeusPedidos(@AuthenticationPrincipal Usuario cliente) {
        return service.listarTodosPedidosParaCliente(cliente.getId());
    }

    @GetMapping("/restaurante/{restauranteId}/ativos")
    public List<PedidoResponseDTO> listarPedidosAtivosPorRestaurante(@PathVariable Long restauranteId) {
        return service.listarPedidosAtivosParaRestaurante(restauranteId);
    }

    @GetMapping("/restaurante/{restauranteId}/todos")
    public List<PedidoResponseDTO> listarTodosPedidosPorRestaurante(@PathVariable Long restauranteId) {
        return service.listarTodosPedidosParaRestaurante(restauranteId);
    }
}
