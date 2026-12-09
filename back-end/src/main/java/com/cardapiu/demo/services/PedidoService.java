package com.cardapiu.demo.services;

import com.cardapiu.demo.dtos.ItemPedidoRequestDTO;
import com.cardapiu.demo.dtos.PedidoRequestDTO;
import com.cardapiu.demo.dtos.PedidoResponseDTO;
import com.cardapiu.demo.dtos.UpdateStatusDTO;
import com.cardapiu.demo.models.*;
import com.cardapiu.demo.repositories.EntregaRepository;
import com.cardapiu.demo.repositories.ItemPedidoRepository;
import com.cardapiu.demo.repositories.PedidoRepository;
import com.cardapiu.demo.repositories.ProdutoRepository;
import com.cardapiu.demo.repositories.RestauranteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class PedidoService {

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private EntregaRepository entregaRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private ItemPedidoRepository itemPedidoRepository;

    @Autowired
    private RestauranteRepository restauranteRepository;

    @Autowired
    private NotificationService notificationService;

    @Transactional
    public PedidoResponseDTO criarPedido(PedidoRequestDTO pedidoRequestDTO, Usuario cliente) {
        Restaurante restaurante = restauranteRepository.findById(pedidoRequestDTO.restauranteId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurante não encontrado: " + pedidoRequestDTO.restauranteId()));

        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setRestaurante(restaurante);
        pedido.setStatus(StatusPedido.PENDENTE);
        pedido.setObservacao(pedidoRequestDTO.observacao());
        pedido.setValorTotal(0.0);
        pedido.setTipoEntrega(pedidoRequestDTO.tipoEntrega()); // Define o tipo de entrega

        Pedido pedidoSalvo = pedidoRepository.save(pedido);

        List<ItemPedido> itensPedido = new ArrayList<>();
        double valorTotalCalculado = 0.0;

        for (ItemPedidoRequestDTO itemDTO : pedidoRequestDTO.itens()) {
            Produto produto = produtoRepository.findById(itemDTO.produtoId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado: " + itemDTO.produtoId()));

            if (produto.getRestaurante() == null || !produto.getRestaurante().getId().equals(restaurante.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Produto não pertence ao restaurante");
            }

            ItemPedido itemPedido = new ItemPedido();
            itemPedido.setPedido(pedidoSalvo);
            itemPedido.setProduto(produto);
            itemPedido.setQuantidade(itemDTO.quantidade());
            itemPedido.setPrecoUnitario(produto.getPreco());
            
            double precoTotalItem = produto.getPreco() * itemDTO.quantidade();
            itemPedido.setPrecoTotal(precoTotalItem); 

            itensPedido.add(itemPedido);
            valorTotalCalculado += precoTotalItem;
        }

        itemPedidoRepository.saveAll(itensPedido);

        pedidoSalvo.setValorTotal(valorTotalCalculado);
        pedidoSalvo.setItens(itensPedido);

        return new PedidoResponseDTO(pedidoSalvo, null);
    }

    @Transactional
    public PedidoResponseDTO atualizarStatus(Long id, UpdateStatusDTO data) {
        Pedido pedido = pedidoRepository.findOneById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado"));

        if (pedido.getStatus() != data.status()) {
            if (!transicaoPermitida(pedido, data.status())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Transição de status inválida");
            }

            pedido.setStatus(data.status());
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    enviarNotificacaoDeStatus(pedido);
                }
            });
        }

        return respostaComEntrega(pedido);
    }

    private boolean transicaoPermitida(Pedido pedido, StatusPedido destino) {
        boolean retirada = pedido.getTipoEntrega() == TipoEntrega.RETIRADA_NO_LOCAL;
        return switch (pedido.getStatus()) {
            case PENDENTE -> destino == StatusPedido.CONFIRMADO || destino == StatusPedido.CANCELADO;
            case CONFIRMADO -> destino == StatusPedido.EM_PREPARO || destino == StatusPedido.CANCELADO;
            case EM_PREPARO -> destino == StatusPedido.CANCELADO
                    || destino == (retirada ? StatusPedido.ENTREGUE : StatusPedido.AGUARDANDO_ENTREGADOR);
            case AGUARDANDO_ENTREGADOR -> destino == StatusPedido.SAIU_PARA_ENTREGA
                    || destino == StatusPedido.CANCELADO;
            case SAIU_PARA_ENTREGA -> destino == StatusPedido.ENTREGUE;
            case ENTREGUE, CANCELADO -> false;
        };
    }

    private void enviarNotificacaoDeStatus(Pedido pedido) {
        Usuario cliente = pedido.getCliente();
        if (cliente == null || cliente.getFcmToken() == null) {
            return;
        }

        String fcmToken = cliente.getFcmToken();
        String titulo = "Atualização do seu Pedido!";
        String corpo = "";

        if (pedido.getStatus() == StatusPedido.SAIU_PARA_ENTREGA) {
            corpo = "Seu pedido saiu para entrega!";
        } else if (pedido.getStatus() == StatusPedido.ENTREGUE) {
            corpo = "Seu pedido foi entregue! Bom apetite!";
        }

        if (!corpo.isEmpty()) {
            notificationService.enviarNotificacao(fcmToken, titulo, corpo);
        }
    }

    @Transactional(readOnly = true)
    public PedidoResponseDTO buscarPedidoParaRastreio(Long pedidoId, Usuario usuario) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado"));

        if (usuario.getRole() != UserRole.ADMIN
                && (pedido.getCliente() == null || !Objects.equals(pedido.getCliente().getId(), usuario.getId()))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado");
        }

        return respostaComEntrega(pedido);
    }

    private PedidoResponseDTO respostaComEntrega(Pedido pedido) {
        Long entregaId = entregaRepository.findByPedidoId(pedido.getId()).map(Entrega::getId).orElse(null);
        return new PedidoResponseDTO(pedido, entregaId);
    }

    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> listarPedidosAtivosParaCliente(Long clienteId) {
        List<StatusPedido> excluidos = List.of(StatusPedido.CANCELADO, StatusPedido.ENTREGUE);
        return pedidoRepository.findAllByClienteIdAndStatusNotIn(clienteId, excluidos).stream()
                .map(pedido -> new PedidoResponseDTO(pedido, null)).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> listarPedidosAtivosParaRestaurante(Long restauranteId) {
        List<StatusPedido> excluidos = List.of(StatusPedido.CANCELADO, StatusPedido.ENTREGUE);
        return pedidoRepository.findAllByRestauranteIdAndStatusNotIn(restauranteId, excluidos).stream()
                .map(pedido -> new PedidoResponseDTO(pedido, null)).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> listarTodosPedidosParaCliente(Long clienteId) {
        return pedidoRepository.findAllByClienteId(clienteId).stream()
                .map(pedido -> new PedidoResponseDTO(pedido, null)).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> listarTodosPedidosParaRestaurante(Long restauranteId) {
        return pedidoRepository.findAllByRestauranteId(restauranteId).stream()
                .map(pedido -> new PedidoResponseDTO(pedido, null)).toList();
    }
}
