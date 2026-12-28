package com.commerceflow.auth.service;
import com.commerceflow.auth.domain.UserAccount;
import com.commerceflow.auth.dto.*;
import com.commerceflow.auth.repository.UserAccountRepository;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
  private final UserAccountRepository users;
  private final PasswordEncoder encoder;
  private final JwtEncoder jwtEncoder;
  private final long ttlSeconds;
  public AuthService(UserAccountRepository users, PasswordEncoder encoder, JwtEncoder jwtEncoder,
                     @Value("${commerceflow.security.access-token-ttl-seconds:900}") long ttlSeconds) {
    this.users=users; this.encoder=encoder; this.jwtEncoder=jwtEncoder; this.ttlSeconds=ttlSeconds;
  }
  @Transactional
  public void register(RegisterRequest request) {
    String email=request.email().trim().toLowerCase(Locale.ROOT);
    if(users.existsByEmailIgnoreCase(email)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already registered");
    users.save(new UserAccount(email,encoder.encode(request.password()),"CUSTOMER"));
  }
  @Transactional(readOnly=true)
  public AuthResponse login(LoginRequest request) {
    UserAccount user=users.findByEmailIgnoreCase(request.email().trim())
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password"));
    if(!user.isEnabled() || !encoder.matches(request.password(),user.getPasswordHash()))
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password");
    Instant now=Instant.now(), expiry=now.plusSeconds(ttlSeconds);
    JwtClaimsSet claims=JwtClaimsSet.builder().issuer("commerceflow-auth").issuedAt(now).expiresAt(expiry)
      .subject(user.getEmail()).claim("uid",user.getId().toString()).claim("roles",List.of(user.getRole())).build();
    JwsHeader header=JwsHeader.with(MacAlgorithm.HS256).build();
    String token=jwtEncoder.encode(JwtEncoderParameters.from(header,claims)).getTokenValue();
    return new AuthResponse(token,"Bearer",expiry,user.getId(),user.getRole());
  }
}
