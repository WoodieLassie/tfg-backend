package es.judith.config;

import es.judith.bo.JwtBO;
import es.judith.exceptions.ForbiddenException;
import es.judith.security.CustomUserDetailsService;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

@Component
public class StompJwtInterceptor implements ChannelInterceptor {

    private final JwtBO jwtBO;
    private final CustomUserDetailsService userDetailsService;

    public StompJwtInterceptor(
            JwtBO jwtBO,
            CustomUserDetailsService userDetailsService) {
        this.jwtBO = jwtBO;
        this.userDetailsService = userDetailsService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null || !StompCommand.CONNECT.equals(accessor.getCommand())) {
            return message;
        }

        String authHeader = accessor.getFirstNativeHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new ForbiddenException("Falta el token Bearer");
        }

        String token = authHeader.substring(7);

        try {
            String username = jwtBO.extractUsername(token);
            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(username);

            if (!jwtBO.validateToken(token, userDetails)) {
                throw new ForbiddenException("Token inválido");
            }

            var authentication =
                    new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null,
                            userDetails.getAuthorities()
                    );

            accessor.setUser(authentication);
            System.out.println("STOMP command: " + accessor.getCommand());
            System.out.println("Authorization: " +
                    accessor.getFirstNativeHeader("Authorization"));
            return message;
        } catch (RuntimeException ex) {
            throw new ForbiddenException("Token inválido", ex);
        }
    }
}
