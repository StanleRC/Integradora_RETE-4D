package mx.edu.utez.rete.service;

import jakarta.annotation.PostConstruct;
import mx.edu.utez.rete.estructuradatos.ListaEnlazada;
import mx.edu.utez.rete.model.Administrador;
import mx.edu.utez.rete.model.Estudiante;
import mx.edu.utez.rete.repository.AdministradorRepository;
import mx.edu.utez.rete.repository.EstudianteRepository;
import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AuthService {

    private final EstudianteRepository estudianteRepository;
    private final AdministradorRepository administradorRepository;

    private final ListaEnlazada<Estudiante> estudiantes = new ListaEnlazada<>();
    private final ListaEnlazada<Administrador> administradores = new ListaEnlazada<>();

    public AuthService(EstudianteRepository estudianteRepository,
                       AdministradorRepository administradorRepository) {
        this.estudianteRepository = estudianteRepository;
        this.administradorRepository = administradorRepository;
    }

    @PostConstruct
    public void inicializarUsuarios() {
        // Aqui se precargan usuarios de prueba en la base de datos
        if (estudianteRepository.count() == 0) {
            estudianteRepository.save(new Estudiante(
                    null, "Stanle Reyes Casimiro", "20253ds108",
                    "20253ds108@utez.edu.mx", "4D", "1234", "ESTUDIANTE"
            ));
        }

        // Aqui se precarga un administrador de prueba en la base de datos
        if (administradorRepository.count() == 0) {
            administradorRepository.save(new Administrador(
                    null, "Coordinador de Talleres", "admin@utez.edu.mx", "admin123", "ADMIN"
            ));
        }

        // Aqui se cargan los usuarios de la base de datos a las listas enlazadas
        for (Estudiante estudiante : estudianteRepository.findAll()) {
            estudiantes.insertar(estudiante);
        }
        for (Administrador administrador : administradorRepository.findAll()) {
            administradores.insertar(administrador);
        }
    }

    // Aqui se manejan las operaciones de autenticación y registro de usuarios y administradores
    public Map<String, Object> login(String identificador, String contrasena) {
        Map<String, Object> respuesta = new HashMap<>();

        if (identificador == null || identificador.isBlank() || contrasena == null || contrasena.isBlank()) {
            respuesta.put("exito", false);
            respuesta.put("mensaje", "Debes ingresar tu correo/matrícula y contraseña.");
            return respuesta;
        }

        String idLimpio = identificador.trim();

        // Buscar primero en la ListaEnlazada de Estudiantes
        Estudiante estEncontrado = estudiantes.buscar(estudiante ->
                (estudiante.getMatricula().equalsIgnoreCase(idLimpio) ||
                        estudiante.getCorreo().equalsIgnoreCase(idLimpio)) &&
                        estudiante.getPassword().equals(contrasena)
        );

        if (estEncontrado != null) {
            respuesta.put("exito", true);
            respuesta.put("mensaje", "Bienvenido, " + estEncontrado.getNombre());
            Map<String, Object> response = new HashMap<>();
            response.put("idEstudiante", estEncontrado.getIdEstudiante());
            response.put("nombre", estEncontrado.getNombre());
            response.put("matricula", estEncontrado.getMatricula());
            response.put("correo", estEncontrado.getCorreo());
            response.put("gradoGrupo", estEncontrado.getGradoGrupo());
            response.put("rol", "ESTUDIANTE");
            respuesta.put("datos", response);
            return respuesta;
        }

        // Si no es estudiante buscar en la ListaEnlazada de Administradores
        Administrador adminEncontrado = administradores.buscar(admin ->
                admin.getCorreo().equalsIgnoreCase(idLimpio) &&
                        admin.getPassword().equals(contrasena)
        );

        if (adminEncontrado != null) {
            respuesta.put("exito", true);
            respuesta.put("mensaje", "Bienvenido, " + adminEncontrado.getNombreCompleto());
            respuesta.put("id", adminEncontrado.getId());
            respuesta.put("nombre", adminEncontrado.getNombreCompleto());
            respuesta.put("correo", adminEncontrado.getCorreo());
            respuesta.put("rol", adminEncontrado.getRol());
            return respuesta;
        }

        respuesta.put("exito", false);
        respuesta.put("mensaje", "Credenciales incorrectas.");
        return respuesta;
    }

    // Obtener datos actualizados del estudiante
    public Map<String, Object> obtenerPerfilEstudiante(Integer id) {
        Estudiante est = estudianteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estudiante no encontrado"));

        Map<String, Object> perfil = new HashMap<>();
        perfil.put("idEstudiante", est.getIdEstudiante());
        perfil.put("nombre", est.getNombre());
        perfil.put("matricula", est.getMatricula());
        perfil.put("correo", est.getCorreo());
        perfil.put("gradoGrupo", est.getGradoGrupo());
        return perfil;
    }

    // Actualizar datos del estudiante
    public Map<String, Object> actualizarPerfilEstudiante(Integer id, Map<String, String> datos) {
        Estudiante est = estudianteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estudiante no encontrado"));

        if (datos == null) {
            throw new RuntimeException("No se enviaron datos para actualizar.");
        }

        if (datos.get("nombre") != null && !datos.get("nombre").isBlank()) {
            est.setNombre(datos.get("nombre").trim());
        }
        if (datos.get("correo") != null && !datos.get("correo").isBlank()) {
            String correo = datos.get("correo").trim();
            if (!correo.toLowerCase().endsWith("@utez.edu.mx")) {
                throw new RuntimeException("Debes usar un correo institucional (@utez.edu.mx).");
            }

            Estudiante correoOcupado = estudiantes.buscar(estudiante ->
                    estudiante.getIdEstudiante() != null &&
                            !estudiante.getIdEstudiante().equals(id) &&
                            estudiante.getCorreo() != null &&
                            estudiante.getCorreo().equalsIgnoreCase(correo)
            );
            if (correoOcupado != null) {
                throw new RuntimeException("Ese correo ya está registrado por otro estudiante.");
            }
            est.setCorreo(correo);
        }
        if (datos.get("gradoGrupo") != null && !datos.get("gradoGrupo").isBlank()) {
            est.setGradoGrupo(datos.get("gradoGrupo").trim());
        }
        if (datos.get("contrasena") != null && !datos.get("contrasena").isBlank()) {
            est.setPassword(datos.get("contrasena").trim());
        }

        Estudiante actualizado = estudianteRepository.save(est);

        Estudiante enlazado = estudiantes.buscar(estudiante ->
                estudiante.getIdEstudiante() != null &&
                        estudiante.getIdEstudiante().equals(id)
        );
        if (enlazado != null) {
            enlazado.setNombre(actualizado.getNombre());
            enlazado.setCorreo(actualizado.getCorreo());
            enlazado.setGradoGrupo(actualizado.getGradoGrupo());
            enlazado.setPassword(actualizado.getPassword());
        }

        Map<String, Object> respuesta = obtenerPerfilEstudiante(id);
        respuesta.put("mensaje", "Perfil actualizado correctamente");
        return respuesta;
    }

    public Map<String, Object> registrar(Estudiante nuevo) {
        Map<String, Object> respuesta = new HashMap<>();

        if (nuevo.getNombre() == null || nuevo.getNombre().isBlank() ||
                nuevo.getMatricula() == null || nuevo.getMatricula().isBlank() ||
                nuevo.getCorreo() == null || nuevo.getCorreo().isBlank() ||
                nuevo.getPassword() == null || nuevo.getPassword().isBlank()) {
            respuesta.put("exito", false);
            respuesta.put("mensaje", "Todos los campos obligatorios deben llenarse.");
            return respuesta;
        }

        if (!nuevo.getCorreo().toLowerCase().endsWith("@utez.edu.mx")) {
            respuesta.put("exito", false);
            respuesta.put("mensaje", "Debes usar un correo institucional (@utez.edu.mx).");
            return respuesta;
        }

        Estudiante duplicado = estudiantes.buscar(estudiante ->
                estudiante.getMatricula().equalsIgnoreCase(nuevo.getMatricula().trim()) ||
                        estudiante.getCorreo().equalsIgnoreCase(nuevo.getCorreo().trim())
        );

        if (duplicado != null) {
            respuesta.put("exito", false);
            respuesta.put("mensaje", "La matrícula o el correo ya están registrados.");
            return respuesta;
        }

        nuevo.setIdEstudiante(null);
        nuevo.setRol("ESTUDIANTE");

        Estudiante guardado = estudianteRepository.save(nuevo);
        estudiantes.insertar(guardado);

        respuesta.put("exito", true);
        respuesta.put("mensaje", "Registro exitoso. Ya puedes iniciar sesión.");
        return respuesta;
    }

    public Map<String, Object> registrarAdministrador(Administrador nuevo) {
        Map<String, Object> respuesta = new HashMap<>();

        if (nuevo.getNombreCompleto() == null || nuevo.getNombreCompleto().isBlank() ||
                nuevo.getCorreo() == null || nuevo.getCorreo().isBlank() ||
                nuevo.getPassword() == null || nuevo.getPassword().isBlank()) {
            respuesta.put("exito", false);
            respuesta.put("mensaje", "Nombre completo, correo y contraseña son obligatorios.");
            return respuesta;
        }

        Administrador duplicado = administradores.buscar(admin ->
                admin.getCorreo().equalsIgnoreCase(nuevo.getCorreo().trim())
        );

        if (duplicado != null) {
            respuesta.put("exito", false);
            respuesta.put("mensaje", "Ya existe un administrador registrado con ese correo.");
            return respuesta;
        }

        nuevo.setId(null);
        if (nuevo.getRol() == null || nuevo.getRol().isBlank()) {
            nuevo.setRol("ADMIN");
        }

        Administrador guardado = administradorRepository.save(nuevo);
        administradores.insertar(guardado);

        respuesta.put("exito", true);
        respuesta.put("mensaje", "Administrador registrado correctamente.");
        return respuesta;
    }

    public Map<String, Object> actualizarAdministrador(int id, Administrador datos) {
        Map<String, Object> respuesta = new HashMap<>();

        Administrador existente = administradores.buscar(a -> a.getId() != null && a.getId() == id);
        if (existente == null) {
            respuesta.put("exito", false);
            respuesta.put("mensaje", "No se encontró el administrador.");
            return respuesta;
        }

        if (datos.getNombreCompleto() == null || datos.getNombreCompleto().isBlank() ||
                datos.getCorreo() == null || datos.getCorreo().isBlank()) {
            respuesta.put("exito", false);
            respuesta.put("mensaje", "Nombre y correo son obligatorios.");
            return respuesta;
        }

        Administrador correoOcupado = administradores.buscar(a ->
                a.getId() != id && a.getCorreo().equalsIgnoreCase(datos.getCorreo().trim())
        );
        if (correoOcupado != null) {
            respuesta.put("exito", false);
            respuesta.put("mensaje", "Ese correo ya está en uso por otro administrador.");
            return respuesta;
        }

        existente.setNombreCompleto(datos.getNombreCompleto().trim());
        existente.setCorreo(datos.getCorreo().trim());
        if (datos.getRol() != null && !datos.getRol().isBlank()) {
            existente.setRol(datos.getRol().trim());
        }

        administradorRepository.save(existente);

        respuesta.put("exito", true);
        respuesta.put("mensaje", "Perfil actualizado correctamente.");
        respuesta.put("id", existente.getId());
        respuesta.put("nombre", existente.getNombreCompleto());
        respuesta.put("correo", existente.getCorreo());
        respuesta.put("rol", existente.getRol());
        return respuesta;
    }

    public List<Administrador> listarAdministradores() {
        return administradores.toList();
    }
}