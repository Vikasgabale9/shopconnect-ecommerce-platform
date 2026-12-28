package com.commerceflow.auth.controller;
import com.commerceflow.auth.dto.*;
import com.commerceflow.auth.service.AuthService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
  private final AuthService service;
  public AuthController(AuthService service){this.service=service;}
  @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
  public Map<String,String> register(@Valid @RequestBody RegisterRequest request){
    service.register(request); return Map.of("message","Registration successful");
  }
  @PostMapping("/login")
  public AuthResponse login(@Valid @RequestBody LoginRequest request){return service.login(request);}
}
