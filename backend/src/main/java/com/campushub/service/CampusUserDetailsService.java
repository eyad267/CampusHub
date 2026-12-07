package com.campushub.service;

import com.campushub.model.User;
import com.campushub.repository.UserRepository;
import java.util.Optional;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CampusUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CampusUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String cleanEmail = email == null ? "" : email.trim().toLowerCase();
        Optional<User> userOptional = userRepository.findByEmailIgnoreCase(cleanEmail);
        if (userOptional.isEmpty()) {
            throw new UsernameNotFoundException("No account found for email: " + cleanEmail);
        }
        User user = userOptional.get();

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .roles(user.getRole())
                .disabled(!user.isActive())
                .build();
    }
}
