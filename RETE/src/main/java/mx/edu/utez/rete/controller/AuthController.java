package mx.edu.utez.rete.controller;

import mx.edu.utez.rete.model.Administrador;
import mx.edu.utez.rete.model.Estudiante;
import mx.edu.utez.rete.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    //Aqui se manejan las operaciones de autenticación y registro de usuarios, tanto estudiantes como administradores

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> credenciales) {
        return authService.login(
                credenciales.get("identificador"),
                credenciales.get("password")
        );
    }

    @PostMapping("/registro")
    public Map<String, Object> registrar(@RequestBody Estudiante estudiante) {
        return authService.registrar(estudiante);
    }

    @PostMapping("/admin/registro")
    public Map<String, Object> registrarAdmin(@RequestBody Administrador admin) {
        return authService.registrarAdministrador(admin);
    }

    @GetMapping("/admin/todos")
    public List<Administrador> listarAdmins() {
        return authService.listarAdministradores();
    }

    @PutMapping("/admin/{id}")
    public Map<String, Object> actualizarAdmin(@PathVariable int id, @RequestBody Administrador admin) {
        return authService.actualizarAdministrador(id, admin);
    }

    @GetMapping("/estudiante/{id}")
    public ResponseEntity<?> obtenerPerfil(@PathVariable Integer id) {
        try {
            return ResponseEntity.ok(authService.obtenerPerfilEstudiante(id));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", e.getMessage()));
        }
    }

    @PutMapping("/estudiante/{id}")
    public ResponseEntity<?> actualizarPerfil(@PathVariable Integer id, @RequestBody Map<String, String> datos) {
        try {
            return ResponseEntity.ok(authService.actualizarPerfilEstudiante(id, datos));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", e.getMessage()));
        }
    }
}