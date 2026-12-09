package mx.edu.utez.rete.service;

import lombok.RequiredArgsConstructor;
import mx.edu.utez.rete.dto.InscripcionResponseDTO;
import mx.edu.utez.rete.model.Estudiante;
import mx.edu.utez.rete.model.Inscripcion;
import mx.edu.utez.rete.model.Taller;
import mx.edu.utez.rete.repository.EstudianteRepository;
import mx.edu.utez.rete.repository.InscripcionRepository;
import mx.edu.utez.rete.repository.TallerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Indica que esta clase contiene la lógica de negocio y permite que Spring la registre como un bean.
@Service
// Lombok genera automáticamente el constructor con todos los campos final declarados abajo.
@RequiredArgsConstructor
public class InscripcionService {

    // Repositorio utilizado para consultar y guardar inscripciones en la base de datos.
    private final InscripcionRepository inscripcionRepository;
    // Repositorio utilizado para obtener los datos personales y académicos del estudiante.
    private final EstudianteRepository estudianteRepository;
    // Repositorio utilizado para consultar talleres y actualizar su cantidad de inscritos.
    private final TallerRepository tallerRepository;

    // Este método solo realiza consultas; readOnly evita cambios accidentales y habilita optimizaciones de lectura.
    @Transactional(readOnly = true)
    public List<InscripcionResponseDTO> obtenerPorEstudiante(Long idEstudiante) {
        // Convierte y valida el identificador recibido antes de usarlo en el repositorio.
        int estudianteId = validarId(idEstudiante, "estudiante");
        // Busca las inscripciones del estudiante que no estén canceladas y las ordena por ID descendente.
        return inscripcionRepository
                .findByIdEstudianteAndEstadoNotOrderByIdInscripcionDesc(estudianteId, "Cancelada")
                // Convierte el resultado de repositorio en un flujo para procesar cada inscripción por separado.
                .stream()
                // Por cada inscripción, ejecuta mapearADTO para construir la respuesta de la API.
                .map(this::mapearADTO)
                // Reúne los DTO creados y los devuelve como una lista nueva.
                .toList();
    }

    // Este método modifica varias entidades; Transactional confirma todos los cambios juntos o revierte todo si ocurre un error.
    @Transactional
    public void cancelarInscripcion(Long idInscripcion, Long idEstudiante) {
        // Valida ambos IDs para evitar convertir valores nulos o fuera del rango válido de enteros.
        int inscripcionId = validarId(idInscripcion, "inscripción");
        int estudianteId = validarId(idEstudiante, "estudiante");

        // Busca la inscripción por su ID o lanza una excepción HTTP 404 si no existe.
        Inscripcion inscripcion = inscripcionRepository.findById(inscripcionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "La inscripción no existe."
                ));

        // Compara el propietario de la inscripción con el estudiante que intenta cancelarla.
        if (!Integer.valueOf(estudianteId).equals(inscripcion.getIdEstudiante())) {
            // Devuelve HTTP 403 cuando una persona intenta cancelar una inscripción que no le pertenece.
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "No tienes permiso para cancelar esta inscripción."
            );
        }

        // Solo permite cancelar inscripciones cuyo estado sea exactamente Confirmada sin importar mayúsculas.
        if (!"Confirmada".equalsIgnoreCase(inscripcion.getEstado())) {
            // Detiene la operación con HTTP 400 si la inscripción ya fue cancelada o tiene otro estado.
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Solo se pueden cancelar inscripciones confirmadas."
            );
        }

        // Cambia el estado de la inscripción y persiste esa modificación.
        inscripcion.setEstado("Cancelada");
        inscripcionRepository.save(inscripcion);

        // Solo intenta disminuir el cupo si la inscripción está asociada a un taller.
        if (inscripcion.getIdTaller() != null) {
            // Busca el taller y ejecuta la actualización únicamente si el taller existe.
            tallerRepository.findById(inscripcion.getIdTaller()).ifPresent(taller -> {
                // Evita dejar el contador de inscritos con un valor negativo.
                if (taller.getInscritosActuales() > 0) {
                    // Resta una plaza ocupada porque la inscripción acaba de cancelarse.
                    taller.setInscritosActuales(taller.getInscritosActuales() - 1);
                    // Guarda el nuevo contador actualizado en la base de datos.
                    tallerRepository.save(taller);
                }
            });
        }
    }

    // Convierte una entidad de inscripción en un objeto de respuesta con datos combinados y listos para mostrar.
    private InscripcionResponseDTO mapearADTO(Inscripcion inscripcion) {
        // Obtiene el taller relacionado, o asigna null si la inscripción no tiene taller asociado.
        Taller taller = inscripcion.getIdTaller() == null
                ? null
                : tallerRepository.findById(inscripcion.getIdTaller()).orElse(null);
        // Obtiene el estudiante relacionado, o asigna null si la inscripción no tiene estudiante asociado.
        Estudiante estudiante = inscripcion.getIdEstudiante() == null
                ? null
                : estudianteRepository.findById(inscripcion.getIdEstudiante()).orElse(null);

        // Construye el DTO paso a paso mediante el patrón builder generado por Lombok.
        return InscripcionResponseDTO.builder()
                // Convierte el ID numérico de Inscripcion a Long, porque ese es el tipo usado por el DTO.
                .idInscripcion(inscripcion.getIdInscripcion() == null
                        ? null : inscripcion.getIdInscripcion().longValue())
                // Incluye el ID del taller solo cuando fue posible encontrar el taller.
                .idTaller(taller == null ? null : taller.getIdTaller().longValue())
                // Usa el nombre real del taller o un texto predeterminado si no existe.
                .nombreTaller(taller != null ? taller.getNombreTaller() : "Taller sin nombre")
                // Entrega la imagen del taller o null cuando no hay información disponible.
                .imagen(taller != null ? taller.getImagen() : null)
                // Muestra el instructor del taller o indica que todavía debe asignarse.
                .instructor(taller != null ? taller.getInstructor() : "Por asignar")
                // Forma el horario completo combinando día, hora de inicio y hora de fin.
                .horario(taller != null
                        ? taller.getDia() + " de " + taller.getHoraInicio() + " a " + taller.getHoraFin()
                        : "Por definir")
                // Incluye el aula del taller o muestra un valor predeterminado.
                .aula(taller != null ? taller.getAula() : "Por definir")
                // Copia directamente el folio de inscripción sin transformaciones adicionales.
                .folio(inscripcion.getFolio())
                // Copia el estado actual: confirmado, cancelado u otro valor permitido.
                .estado(inscripcion.getEstado())
                // Usa el nombre del estudiante encontrado o un texto genérico como respaldo.
                .nombreAlumno(estudiante != null ? estudiante.getNombre() : "Estudiante")
                // Usa la matrícula del estudiante o N/A si no se pudo recuperar.
                .matricula(estudiante != null ? estudiante.getMatricula() : "N/A")
                // Finaliza el builder y crea la instancia concreta de InscripcionResponseDTO.
                .build();
    }

    // Valida que un ID recibido sea un número positivo y que pueda representarse como Integer.
    private int validarId(Long id, String tipo) {
        // Rechaza valores nulos, menores que uno y números mayores que el máximo permitido por Java.
        if (id == null || id < 1 || id > Integer.MAX_VALUE) {
            // Responde HTTP 400 para indicar que el parámetro enviado por el cliente no es válido.
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El id de " + tipo + " no es válido.");
        }
        // Convierte el valor validado de Long a int para enviarlo a los repositorios JPA.
        return id.intValue();
    }
}