package org.example.service;


import org.example.dto.request.CreateUserRequest;
import org.example.dto.response.UserResponse;
import org.example.exception.DuplicateResourceException;
import org.example.exception.UserNotFoundException;
import org.example.model.Role;
import org.example.model.User;
import org.example.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder){
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request){
        if(userRepository.existsByUsername(request.username())){
            throw new DuplicateResourceException("Потребителското име '" + request.username() + "' вече е заето.");
        }
        if(userRepository.existsByEmail(request.email())){
            throw new DuplicateResourceException("Имейл адресът '" + request.email() + "'вече е регистриран.");
        }

        User user = new User(
                request.username(),
                request.email(),
                request.fullName(),
                passwordEncoder.encode("ChangeMe123!"),
                Role.USER
        );
        User savedUser = userRepository.save(user);
        return UserResponse.fromEntity(savedUser);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id){
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("Потребителят с ID: " + id + " не беше намерен."));
        return UserResponse.fromEntity(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers(){
        return userRepository.findAll().stream()
                .map(UserResponse::fromEntity)
                .toList();
    }
}
