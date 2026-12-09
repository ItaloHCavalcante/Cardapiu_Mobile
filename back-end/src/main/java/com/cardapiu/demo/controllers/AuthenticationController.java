package com.cardapiu.demo.controllers;

import com.cardapiu.demo.dtos.AuthenticationDTO;
import com.cardapiu.demo.dtos.LoginResponseDTO;
import com.cardapiu.demo.dtos.MensagemErroDTO;
import com.cardapiu.demo.dtos.RegisterDTO;
import com.cardapiu.demo.infra.security.TokenService;
import com.cardapiu.demo.models.UserRole;
import com.cardapiu.demo.models.Usuario;
import com.cardapiu.demo.repositories.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("auth")
public class AuthenticationController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UsuarioRepository repository;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private PasswordEncoder passwordEncoder; // Alterado de BCryptPasswordEncoder para PasswordEncoder

    @PostMapping("/login")
    public ResponseEntity login(@RequestBody @Valid AuthenticationDTO data) {
        var usernamePassword = new UsernamePasswordAuthenticationToken(data.login(), data.senha());
        var auth = this.authenticationManager.authenticate(usernamePassword);
        var token = tokenService.gerarToken((Usuario) auth.getPrincipal());

        return ResponseEntity.ok(new LoginResponseDTO(token));
    }

    @PostMapping("/register")
    public ResponseEntity register(@RequestBody @Valid RegisterDTO data) {
        if (this.repository.findByLogin(data.login()) != null) {
            return ResponseEntity.badRequest().body(new MensagemErroDTO(400, "Login já cadastrado no sistema."));
        }

        String encryptedPassword = passwordEncoder.encode(data.senha());

        Usuario novoUsuario = new Usuario();
        novoUsuario.setLogin(data.login());
        novoUsuario.setSenha(encryptedPassword);
        novoUsuario.setRole(UserRole.USER);
        novoUsuario.setNome(null);

        this.repository.save(novoUsuario);

        return ResponseEntity.ok().build();
    }
}