package com.jspm.Service;

import com.jspm.RequestDTO.LoginRequestDTO;
import com.jspm.RequestDTO.RegisterRequestDTO;
import com.jspm.ResponseDTO.LibrarianResponseDTO;
import com.jspm.ResponseDTO.LoginResponseDTO;

public interface AuthService {
    LoginResponseDTO login(LoginRequestDTO request);
    LibrarianResponseDTO register(RegisterRequestDTO request);
}