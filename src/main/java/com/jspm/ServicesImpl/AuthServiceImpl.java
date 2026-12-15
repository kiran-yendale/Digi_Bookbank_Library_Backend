package com.jspm.ServicesImpl;

import com.jspm.Entity.Librarian;
import com.jspm.Repository.LibrarianRepository;
import com.jspm.RequestDTO.LoginRequestDTO;
import com.jspm.RequestDTO.RegisterRequestDTO;
import com.jspm.ResponseDTO.LibrarianResponseDTO;
import com.jspm.ResponseDTO.LoginResponseDTO;
import com.jspm.Service.AuthService;
import com.jspm.Util.JwtUtil;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final LibrarianRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthServiceImpl(LibrarianRepository repository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public LoginResponseDTO login(LoginRequestDTO request) {
        Librarian librarian = repository.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!librarian.isActive() || !passwordEncoder.matches(request.password(), librarian.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String token = jwtUtil.generateToken(librarian.getEmail(), librarian.getRole());
        return new LoginResponseDTO(token, librarian.getFullName(), librarian.getEmail(), librarian.getRole());
    }

    @Override
    public LibrarianResponseDTO register(RegisterRequestDTO request) {
        String email = request.email().trim().toLowerCase();
        if (repository.existsByEmail(email)) {
            throw new IllegalStateException("Email already registered");
        }

        Librarian librarian = new Librarian();
        librarian.setFullName(request.fullName().trim());
        librarian.setEmail(email);
        librarian.setPassword(passwordEncoder.encode(request.password()));
        librarian.setPhone(request.phone());
        Librarian saved = repository.save(librarian);

        return new LibrarianResponseDTO(saved.getId(), saved.getFullName(),
                saved.getEmail(), saved.getPhone(), saved.getRole());
    }
}