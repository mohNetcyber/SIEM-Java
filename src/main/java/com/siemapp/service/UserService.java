package com.siemapp.service;

import com.siemapp.model.UserEntity;
import com.siemapp.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserEntity> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<UserEntity> getUserById(Long id) {
        return userRepository.findById(id);
    }

    public Optional<UserEntity> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    /**
     * Vérifie si un utilisateur existe par son nom d'utilisateur
     */
    public boolean existsByUsername(String username) {
        return userRepository.findByUsername(username).isPresent();
    }

    @Transactional
    public UserEntity createUser(String username, String password, String roles) {
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRoles(roles);
        return userRepository.save(user);
    }

    @Transactional
    public boolean updateUserProfile(String username, String newPassword) {
        Optional<UserEntity> userOpt = userRepository.findByUsername(username);
        if (userOpt.isPresent()) {
            UserEntity user = userOpt.get();
            if (newPassword != null && !newPassword.isEmpty()) {
                user.setPassword(passwordEncoder.encode(newPassword));
            }
            userRepository.save(user);
            return true;
        }
        return false;
    }

    @Transactional
    public boolean updateUser(Long id, String username, String password, String roles) {
        Optional<UserEntity> userOpt = userRepository.findById(id);
        if (userOpt.isPresent()) {
            UserEntity user = userOpt.get();
            user.setUsername(username);
            if (password != null && !password.isEmpty()) {
                user.setPassword(passwordEncoder.encode(password));
            }
            user.setRoles(roles);
            userRepository.save(user);
            return true;
        }
        return false;
    }

    @Transactional
    public boolean deleteUser(Long id) {
        if (userRepository.existsById(id)) {
            userRepository.deleteById(id);
            return true;
        }
        return false;
    }

    /**
     * Récupère tous les utilisateurs ayant le rôle ANALYST
     */
    public List<UserEntity> getAnalysts() {
        return userRepository.findByRolesContaining("ANALYST");
    }

    /**
     * Récupère tous les utilisateurs pouvant recevoir des alertes (ANALYST ou ADMIN)
     */
    public List<UserEntity> getAssignableUsers() {
        List<UserEntity> analysts = userRepository.findByRolesContaining("ANALYST");
        List<UserEntity> admins = userRepository.findByRolesContaining("ADMIN");

        // Fusionner les listes sans doublons
        java.util.Set<UserEntity> allUsers = new java.util.LinkedHashSet<>(analysts);
        allUsers.addAll(admins);

        return new java.util.ArrayList<>(allUsers);
    }
}