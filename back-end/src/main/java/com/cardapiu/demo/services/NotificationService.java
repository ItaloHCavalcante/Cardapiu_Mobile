package com.cardapiu.demo.services;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final Optional<FirebaseMessaging> firebaseMessaging;

    public NotificationService(Optional<FirebaseMessaging> firebaseMessaging) {
        this.firebaseMessaging = firebaseMessaging;
    }

    public void enviarNotificacao(String tokenDispositivo, String titulo, String corpo) {
        if (firebaseMessaging.isEmpty() || tokenDispositivo == null || tokenDispositivo.isBlank()) {
            return;
        }

        Notification notification = Notification.builder()
                .setTitle(titulo)
                .setBody(corpo)
                .build();
        Message message = Message.builder()
                .setToken(tokenDispositivo)
                .setNotification(notification)
                .build();

        try {
            firebaseMessaging.get().send(message);
        } catch (FirebaseMessagingException e) {
            log.warn("Falha ao enviar notificação Firebase: {}", e.getErrorCode());
        }
    }
}
