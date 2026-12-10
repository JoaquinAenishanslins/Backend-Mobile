package cl.duoc.corpaliv.auth.Service;

import cl.duoc.corpaliv.auth.Model.*;
import cl.duoc.corpaliv.auth.Repository.UserRepository;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;
import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final HashService hashService;

    public UserService(UserRepository userRepository, JwtService jwtService, HashService hashService) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.hashService = hashService;
    }

    public String login (String email, String password) {
        UserModel userModel = userRepository.findByEmail(email);
        if (userModel == null ) return null;
        
        String hashedInput = hashService.sha1(password);
        if (!hashedInput.equals(userModel.getPassword())) return null;

        return jwtService.generateToken(email, userModel.getRole().name());

    }

    public Map<String, String> getUser(String token) {

        String email = jwtService.getEmailFromToken(token);
        if (email == null) return null;

        UserModel user = userRepository.findByEmail(email);
        if (user == null) return null;

        Map<String, String> perfil = new HashMap<>();
        perfil.put("email", user.getEmail());
        perfil.put("role", user.getRole().name());
        return perfil;

    }

    private static final SecureRandom RANDOM = new SecureRandom();

    public String generateResetCode(String email) {
        UserModel user = userRepository.findByEmail(email);
        if (user == null) return null;

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        user.setResetCode(code);
        user.setResetCodeExpiration(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);
        return code;

    }

    public boolean resetPassword(String email, String code, String newPassword) {
        if (email == null || code == null || newPassword == null) return false;
        if (newPassword.length() < 6) return false;

        UserModel user = userRepository.findByEmail(email);
        if (user == null) return false;
        if (user.getResetCode() == null || !user.getResetCode().equals(code)) return false;
        if (user.getResetCodeExpiration() == null || user.getResetCodeExpiration().isBefore(LocalDateTime.now())) return false;

        user.setPassword(hashService.sha1(newPassword));
        user.setResetCode(null);
        user.setResetCodeExpiration(null);
        userRepository.save(user);
        return true;
    }

    public String register(String email, String password, String roleStr) {
        UserModel existingUser = userRepository.findByEmail(email);
        if (existingUser != null) {
            return "Usuario ya existe!";
        }

        Role role;
        try {
            role = Role.valueOf(roleStr == null ? "" : roleStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return "Rol inválido!, Usar EMPRESA, DONANTE O VOLUNTARIO";
        }

        if (role == Role.ADMIN) {
            return "No se puede registrar un usuario con rol ADMIN!";
        }

        UserModel newUser = new UserModel();
        newUser.setEmail(email);
        newUser.setPassword(hashService.sha1(password));
        newUser.setRole(role);

        userRepository.save(newUser);
        return "Usuario registrado exitosamente!";

    }


}
