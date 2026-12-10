package com.fleetpulse.coreapi.adapters.in.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

/** FTW-60 criterion 3: CONNECT needs a valid Keycloak token. */
class StompAuthInterceptorTest {

    private final JwtDecoder decoder = mock(JwtDecoder.class);
    private final StompAuthInterceptor interceptor =
            new StompAuthInterceptor(decoder, new JwtAuthenticationConverter());
    private final MessageChannel channel = mock(MessageChannel.class);

    @Test
    void validTokenSetsTheUserOfTheSession() {
        when(decoder.decode("good")).thenReturn(Jwt.withTokenValue("good")
                .header("alg", "RS256").subject("user-1").issuedAt(Instant.now()).build());
        Message<byte[]> connect = connect("Bearer good");

        interceptor.preSend(connect, channel);

        assertThat(StompHeaderAccessor.wrap(connect).getUser().getName()).isEqualTo("user-1");
    }

    @Test
    void connectWithoutTokenIsRejected() {
        assertThatThrownBy(() -> interceptor.preSend(connect(null), channel))
                .isInstanceOf(MessageDeliveryException.class);
    }

    @Test
    void connectWithInvalidTokenIsRejected() {
        when(decoder.decode("bad")).thenThrow(new BadJwtException("expired"));

        assertThatThrownBy(() -> interceptor.preSend(connect("Bearer bad"), channel))
                .isInstanceOf(MessageDeliveryException.class);
    }

    private static Message<byte[]> connect(String authorization) {
        StompHeaderAccessor stomp = StompHeaderAccessor.create(StompCommand.CONNECT);
        if (authorization != null) {
            stomp.setNativeHeader("Authorization", authorization);
        }
        stomp.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], stomp.getMessageHeaders());
    }
}
