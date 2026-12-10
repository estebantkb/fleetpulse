package com.fleetpulse.coreapi.adapters.in.websocket;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

/**
 * Checks the Keycloak token on the STOMP CONNECT (Confluence 4.7). A browser cannot send an
 * {@code Authorization} header in the WebSocket handshake, so the app sends it in the CONNECT
 * frame. A missing or invalid token gets an ERROR frame and the connection is closed.
 */
class StompAuthInterceptor implements ChannelInterceptor {

    private static final Logger log = LoggerFactory.getLogger(StompAuthInterceptor.class);
    private static final String BEARER = "Bearer ";

    private final JwtDecoder jwtDecoder;
    private final JwtAuthenticationConverter jwtConverter;

    StompAuthInterceptor(JwtDecoder jwtDecoder, JwtAuthenticationConverter jwtConverter) {
        this.jwtDecoder = jwtDecoder;
        this.jwtConverter = jwtConverter;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor stomp = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (stomp != null && StompCommand.CONNECT.equals(stomp.getCommand())) {
            Authentication user = authenticate(stomp.getFirstNativeHeader("Authorization"));
            stomp.setUser(user);
            log.info("WebSocket connect user={}", user.getName());
        }
        return message;
    }

    private Authentication authenticate(String header) {
        if (header == null || !header.startsWith(BEARER)) {
            throw new MessageDeliveryException("Missing bearer token on CONNECT");
        }
        try {
            return jwtConverter.convert(jwtDecoder.decode(header.substring(BEARER.length())));
        } catch (JwtException e) {
            throw new MessageDeliveryException("Invalid token on CONNECT");
        }
    }
}
