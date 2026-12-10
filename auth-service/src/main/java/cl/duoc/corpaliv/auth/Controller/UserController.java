package cl.duoc.corpaliv.auth.Controller;

import cl.duoc.corpaliv.auth.Service.UserService;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*")
public class UserController {
    
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, String>> me(@RequestHeader(value = "Authorization", required = false) String authorization) {

        Map<String, String> perfil = userService.getUser(authorization);
        if (perfil == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Token inválido o ausente"));
        }
        return ResponseEntity.ok(perfil);

    }

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String password = request.get("password");
        String token = userService.login(email, password);

        Map<String, String> response = new HashMap<>();
        if (token == null) {
            response.put("status", "error");
            response.put("token", token);
        } else {
            response.put("status", "ok");
            response.put("token", token);
        }
        return response;
    }

    @PostMapping("/register")
    public Map<String, String> register(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String password = request.get("password");
        String role = request.get("role");
        String result = userService.register(email, password, role);

        Map<String, String> response = new HashMap<>();
        response.put("message", result);
        return response;
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String code = userService.generateResetCode(email);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Si el correo existe, se enviará un código de recuperación.");
        if (code != null) {
            response.put("code", code);
        } 
        return response;
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String code = request.get("code");
        String newPassword = request.get("newPassword");

        boolean ok = userService.resetPassword(email, code, newPassword);
        if (!ok) {
            return ResponseEntity.badRequest().body(Map.of("error", "Código inválido o expirado"));
        }
        return ResponseEntity.ok(Map.of("message", "Contraseña actualizada exitosamente"));
    }

}
