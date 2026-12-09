package com.cardapiu.demo.exceptions;


import com.cardapiu.demo.dtos.MensagemErroDTO;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<MensagemErroDTO> handleBadCredentials(BadCredentialsException ex) {
        MensagemErroDTO erro = new MensagemErroDTO(HttpStatus.UNAUTHORIZED.value(), "Usuário ou senha inválidos.");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(erro);
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<MensagemErroDTO> handleUsernameNotFound(UsernameNotFoundException ex) {
        MensagemErroDTO erro = new MensagemErroDTO(HttpStatus.UNAUTHORIZED.value(), "Usuário ou senha inválidos.");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(erro);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<MensagemErroDTO> handleConstraintViolation(DataIntegrityViolationException ex) {
        MensagemErroDTO erro = new MensagemErroDTO(
                HttpStatus.CONFLICT.value(),
                "Erro: Não é possível deletar este item pois existem outros registros vinculados a ele."
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(erro);
    }
}
