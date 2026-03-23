package com.siemapp.security;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.siemapp.repository.UserRepository;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private static final Logger logger = LoggerFactory.getLogger(UserDetailsServiceImpl.class);

    private final UserRepository userRepository;

    public UserDetailsServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByUsername(username)
                .map(u -> {
                    logger.info("Loading user: {} with roles from DB: '{}'", u.getUsername(), u.getRoles());
                    
                    List<SimpleGrantedAuthority> authorities = u.getRoles() == null 
                            ? List.of() 
                            : Arrays.stream(u.getRoles().split(","))
                                    .map(String::trim)
                                    .filter(s -> !s.isEmpty())
                                    .map(s -> s.toUpperCase())
                                    .map(SimpleGrantedAuthority::new)
                                    .collect(Collectors.toList());

                    logger.info("Granted authorities for user {}: {}", u.getUsername(), authorities);

                    return User.withUsername(u.getUsername())
                            .password(u.getPassword())
                            .authorities(authorities)
                            .build();
                })
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non trouvé : " + username));
    }
}