package cl.duoc.corpaliv.auth.Config;

import cl.duoc.corpaliv.auth.Model.*;
import cl.duoc.corpaliv.auth.Repository.UserRepository;
import cl.duoc.corpaliv.auth.Service.HashService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final HashService hashService;

    public AdminSeeder(UserRepository userRepository, HashService hashService) {
        this.userRepository = userRepository;
        this.hashService = hashService;
    }

    @Override
    public void run(String... args) {
        String email = "admin@corpaliv.cl";
        if (userRepository.findByEmail(email) != null) return;

        UserModel admin = new UserModel();
        admin.setEmail(email);
        admin.setPassword(hashService.sha1("admin123"));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
        System.out.println("Admin user created: " + email);
    
    }
}
