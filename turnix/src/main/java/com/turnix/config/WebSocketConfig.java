package com.turnix.config;

import com.turnix.security.JwtUtil;
import com.turnix.model.Usuario;
import com.turnix.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.List;
import java.util.Optional;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtUtil jwtUtil;
    private final UsuarioRepository usuarioRepo;

    public WebSocketConfig(JwtUtil jwtUtil, UsuarioRepository usuarioRepo) {
        this.jwtUtil = jwtUtil;
        this.usuarioRepo = usuarioRepo;
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // /topic broadcast (cola); /queue privado (chat); /user para mensajes a usuario
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .withSockJS();
        // También endpoint WS puro (sin SockJS) para clientes nativos
        registry.addEndpoint("/ws-native").setAllowedOriginPatterns("*");
    }

    /** Interceptor que valida JWT en el frame CONNECT y asocia Principal. */
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor acc = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (acc != null && StompCommand.CONNECT.equals(acc.getCommand())) {
                    String token = acc.getFirstNativeHeader("Authorization");
                    if (token != null && token.startsWith("Bearer ")) token = token.substring(7);
                    if (token != null && !token.isBlank()) {
                        try {
                            Claims claims = jwtUtil.parse(token);
                            String username = claims.getSubject();
                            String rol = claims.get("rol", String.class);
                            Optional<Usuario> u = usuarioRepo.findByUsuario(username);
                            if (u.isPresent()) {
                                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                        username, null,
                                        List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
                                acc.setUser(auth);
                            }
                        } catch (Exception e) {
                            // token inválido: no se asigna user, los handlers protegidos rechazarán
                        }
                    }
                }
                return message;
            }
        });
    }
}
