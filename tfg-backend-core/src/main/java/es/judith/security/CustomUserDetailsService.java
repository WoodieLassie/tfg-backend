package es.judith.security;

import es.judith.dao.UserRepository;
import es.judith.domain.user.User;
import es.judith.domain.user.UserPrincipal;
import es.judith.exceptions.ForbiddenException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws ForbiddenException {
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new ForbiddenException("Credenciales incorrectas");
        }
        return new UserPrincipal(user);
    }
}
