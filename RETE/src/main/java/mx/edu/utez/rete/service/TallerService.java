package mx.edu.utez.rete.service;

import jakarta.annotation.PostConstruct;
import mx.edu.utez.rete.estructuradatos.BusquedaBinaria;
import mx.edu.utez.rete.estructuradatos.Cola;
import mx.edu.utez.rete.estructuradatos.ListaEnlazada;
import mx.edu.utez.rete.estructuradatos.Pila;
import mx.edu.utez.rete.model.Estudiante;
import mx.edu.utez.rete.model.Inscripcion;
import mx.edu.utez.rete.model.Taller;
import mx.edu.utez.rete.repository.EstudianteRepository;
import mx.edu.utez.rete.repository.InscripcionRepository;
import mx.edu.utez.rete.repository.TallerRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
public class TallerService {

    private final TallerRepository tallerRepository;
    private final InscripcionRepository inscripcionRepository;
    private final EstudianteRepository estudianteRepository;

    private final ListaEnlazada<Taller> talleres = new ListaEnlazada<>();
    private final ListaEnlazada<Inscripcion> inscripciones = new ListaEnlazada<>();
    private final Pila<String> historialMovimientos = new Pila<>();
    private final Cola<String> colaEspera = new Cola<>();

    public TallerService(TallerRepository tallerRepository,
                         InscripcionRepository inscripcionRepository,
                         EstudianteRepository estudianteRepository) {
        this.tallerRepository = tallerRepository;
        this.inscripcionRepository = inscripcionRepository;
        this.estudianteRepository = estudianteRepository;
    }

    @PostConstruct
    public void inicializarDatos() {
        if (tallerRepository.count() == 0) {
            tallerRepository.save(new Taller(null, "Voleibol", "Entrenamiento y torneos", "Prof. Carlos", "Lunes", LocalTime.of(14, 0), LocalTime.of(16, 0), "Cancha 1", "/img/talleres/Voli.png", 20, 16, true));
            tallerRepository.save(new Taller(null, "Basquetbol", "Fundamentos y práctica", "Prof. Ana", "Lunes", LocalTime.of(15, 0), LocalTime.of(17, 0), "Cancha 2", "/img/talleres/basquet.png", 15, 8, true));
            tallerRepository.save(new Taller(null, "Pintura", "Técnicas en óleo", "Mtra. Elena", "Miércoles", LocalTime.of(14, 0), LocalTime.of(16, 0), "Aula Arte 2", "/img/talleres/pintura.png", 12, 5, true));
            tallerRepository.save(new Taller(null, "Canto", "Vocalización y ensamble", "Prof. Luis", "Viernes", LocalTime.of(13, 0), LocalTime.of(15, 0), "Auditorio", "/img/talleres/canto-1.png", 10, 6, true));
        }

        for (Taller taller : tallerRepository.findAll()) {
            if ("Canto".equalsIgnoreCase(taller.getNombreTaller()) &&
                    (taller.getImagen() == null || taller.getImagen().isBlank())) {
                taller.setImagen("/img/talleres/canto-1.png");
                tallerRepository.save(taller);
            }
            talleres.insertar(taller);
        }
        for (Inscripcion inscripcion : inscripcionRepository.findAll()) {
            inscripciones.insertar(inscripcion);
        }
        historialMovimientos.push("Sistema iniciado: " + talleres.getTamanio() + " talleres cargados en memoria");
    }

    public List<Taller> obtenerCatalogo(String busqueda, String ordenarPor) {
        ListaEnlazada<Taller> filtrados = talleres.filtrar(taller -> taller.isActivo() &&
                (busqueda == null || busqueda.isBlank() ||
                        (taller.getNombreTaller() != null &&
                                taller.getNombreTaller().toLowerCase().contains(busqueda.toLowerCase()))));

        if ("nombre".equalsIgnoreCase(ordenarPor)) {
            filtrados.ordenar(Comparator.comparing(
                    t -> t.getNombreTaller() == null ? "" : t.getNombreTaller(),
                    String.CASE_INSENSITIVE_ORDER
            ));
        } else if ("cupo".equalsIgnoreCase(ordenarPor)) {
            filtrados.ordenar(Comparator.comparingInt(taller -> (taller.getCupoMaximo() - taller.getInscritosActuales())));
        }
        return filtrados.toList();
    }

    // Ordena por ID con Burbuja y aplica Busqueda Binaria
    public Taller buscarTallerPorIdBinario(int idTaller) {
        ListaEnlazada<Taller> copiaOrdenada = talleres.filtrar(taller -> taller.getIdTaller() != null);
        Comparator<Taller> porId = Comparator.comparingInt(Taller::getIdTaller);
        copiaOrdenada.ordenar(porId);

        Taller clave = new Taller();
        clave.setIdTaller(idTaller);

        return BusquedaBinaria.buscar(copiaOrdenada.toList(), clave, porId);
    }

    public String inscribirAlumno(int idEstudiante, int idTaller) {
        Inscripcion inscripcionActiva = inscripciones.buscar(
                inscripcion -> inscripcion.getIdEstudiante() == idEstudiante && "Confirmada".equalsIgnoreCase(inscripcion.getEstado())
        );
        if (inscripcionActiva != null) {
            Taller tallerActual = buscarTallerPorIdBinario(inscripcionActiva.getIdTaller());
            String nombreActual = (tallerActual != null) ? tallerActual.getNombreTaller() : "otro taller";
            return "Hay un error porque ya estas inscrito en " + nombreActual + ". Solo puedes cursar un taller a la vez";
        }

        // Buscar taller usando Busqueda Binaria
        Taller tallerDestino = buscarTallerPorIdBinario(idTaller);
        if (tallerDestino == null || !tallerDestino.isActivo()) {
            return " El taller no existe o no esta activo :(";
        }

        // Si el taller esta lleno, ponemos al estudiante en la cola de espera
        if ("lleno".equals(tallerDestino.getEstadoCupo())) {
            Estudiante estudiante = estudianteRepository.findById(idEstudiante).orElse(null);
            String nombreEst = (estudiante != null) ? estudiante.getNombre() + " (" + estudiante.getMatricula() + ")" : "Estudiante #" + idEstudiante;
            String turno = nombreEst + " -> Taller: " + tallerDestino.getNombreTaller();
            colaEspera.encolar(turno);
            historialMovimientos.push("Cola de espera: " + turno);
            return "El taller ya alcanzo su cupo maximo. Te agregamos a la cola de espera en el turno: " + colaEspera.getTamanio() + " :D";
        }

        tallerDestino.setInscritosActuales(tallerDestino.getInscritosActuales() + 1);
        tallerRepository.save(tallerDestino);

        String folio = "RETE-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Inscripcion nueva = new Inscripcion(null, folio, idEstudiante, idTaller, LocalDateTime.now(), "Confirmada");
        Inscripcion guardada = inscripcionRepository.save(nueva);
        inscripciones.insertar(guardada);

        historialMovimientos.push("Inscripción: Estudiante #" + idEstudiante + " en " + tallerDestino.getNombreTaller() + " (" + folio + ")");
        return "Inscripcion confirmada con folio " + folio;
    }

    public List<Map<String, Object>> obtenerInscripcionesAlumno(int idEstudiante) {
        ListaEnlazada<Inscripcion> delAlumno = inscripciones.filtrar(i -> i.getIdEstudiante() == idEstudiante);
        Estudiante alumno = estudianteRepository.findById(idEstudiante).orElse(null);
        List<Map<String, Object>> resultado = new ArrayList<>();

        for (Inscripcion inscripcion : delAlumno.toList()) {
            Taller taller = buscarTallerPorIdBinario(inscripcion.getIdTaller());
            Map<String, Object> detalle = new HashMap<>();
            detalle.put("idInscripcion", inscripcion.getIdInscripcion());
            detalle.put("idTaller", inscripcion.getIdTaller());
            detalle.put("folio", inscripcion.getFolio());
            detalle.put("estado", inscripcion.getEstado());
            detalle.put("fechaInscripcion", inscripcion.getFechaInscripcion().toString());
            detalle.put("nombreAlumno", alumno != null ? alumno.getNombre() : "Estudiante");
            detalle.put("matricula", alumno != null ? alumno.getMatricula() : "");

            if (taller != null) {
                detalle.put("nombreTaller", taller.getNombreTaller());
                detalle.put("instructor", taller.getInstructor());
                detalle.put("imagen", taller.getImagen());
                detalle.put("horario", taller.getDia() + " de " + taller.getHoraInicio() + " a " + taller.getHoraFin());
                detalle.put("aula", taller.getAula());
            }
            resultado.add(detalle);
        }
        return resultado;
    }

    public String cancelarInscripcion(int idInscripcion, int idEstudiante) {
        Inscripcion inscripcion = inscripciones.buscar(
                i -> i.getIdInscripcion() == idInscripcion &&
                        i.getIdEstudiante() == idEstudiante &&
                        "Confirmada".equalsIgnoreCase(i.getEstado())
        );

        if (inscripcion == null) {
            return "No se encontró una inscripción activa para cancelar";
        }

        inscripcion.setEstado("Cancelada");
        inscripcionRepository.save(inscripcion);

        Taller taller = buscarTallerPorIdBinario(inscripcion.getIdTaller());
        String nombreTaller = "Taller #" + inscripcion.getIdTaller();
        if (taller != null && taller.getInscritosActuales() > 0) {
            taller.setInscritosActuales(taller.getInscritosActuales() - 1);
            tallerRepository.save(taller);
            nombreTaller = taller.getNombreTaller();
        }

        historialMovimientos.push("Cancelacion: Estudiante #" + idEstudiante + " libero un lugar en " + nombreTaller);
        return "Inscripción cancelada, el cupo ha sido liberado y ya puedes elegir otro taller";
    }

    public List<Taller> obtenerTodosParaAdmin() {
        return talleres.toList();
    }

    public String guardarTaller(Taller datos) {
        if (datos == null) {
            return "No se recibieron datos del taller";
        }
        if (datos.getNombreTaller() == null || datos.getNombreTaller().isBlank() ||
                datos.getInstructor() == null || datos.getInstructor().isBlank() ||
                datos.getDia() == null || datos.getDia().isBlank() ||
                datos.getAula() == null || datos.getAula().isBlank()) {
            return "Nombre del taller, instructor, día y aula son obligatorios";
        }

        datos.setNombreTaller(datos.getNombreTaller().trim());
        datos.setInstructor(datos.getInstructor().trim());
        datos.setDia(datos.getDia().trim());
        datos.setAula(datos.getAula().trim());
        datos.setDescripcion(datos.getDescripcion() == null ? "" : datos.getDescripcion().trim());
        datos.setImagen(normalizarImagen(datos.getImagen()));

        if (datos.getCupoMaximo() <= 0) {
            return "El cupo maximo debe ser mayor a cero";
        }
        if (datos.getHoraInicio() == null || datos.getHoraFin() == null ||
                !datos.getHoraInicio().isBefore(datos.getHoraFin())) {
            return "La hora de inicio debe ser anterior a la hora de fin";
        }

        if (datos.getIdTaller() == null || datos.isActivo()) {
            Taller cruceInstructor = talleres.buscar(t ->
                    (datos.getIdTaller() == null || !Objects.equals(t.getIdTaller(), datos.getIdTaller())) &&
                            t.isActivo() &&
                            t.getInstructor() != null &&
                            t.getInstructor().trim().equalsIgnoreCase(datos.getInstructor()) &&
                            t.getDia() != null &&
                            t.getDia().trim().equalsIgnoreCase(datos.getDia()) &&
                            t.getHoraInicio() != null &&
                            t.getHoraFin() != null &&
                            t.getHoraInicio().isBefore(datos.getHoraFin()) &&
                            datos.getHoraInicio().isBefore(t.getHoraFin())
            );

            if (cruceInstructor != null) {
                return "El instructor " + datos.getInstructor() + " ya imparte " +
                        cruceInstructor.getNombreTaller() + " en ese horario";
            }
        }

        if (datos.getIdTaller() == null) {
            datos.setInscritosActuales(0);
            datos.setActivo(true);
            Taller guardado = tallerRepository.save(datos);
            talleres.insertar(guardado);
            historialMovimientos.push("Admin crea taller: " + guardado.getNombreTaller());
            return "Taller creado correctamente";
        } else {
            Taller existente = buscarTallerPorIdBinario(datos.getIdTaller());
            if (existente == null) {
                return "No se encontro el taller a editar";
            }
            if (datos.getCupoMaximo() < existente.getInscritosActuales()) {
                return "El nuevo cupo no puede ser menor a los alumnos ya inscritos (" +
                        existente.getInscritosActuales() + ")";
            }

            existente.setNombreTaller(datos.getNombreTaller());
            existente.setDescripcion(datos.getDescripcion());
            existente.setInstructor(datos.getInstructor());
            existente.setDia(datos.getDia());
            existente.setHoraInicio(datos.getHoraInicio());
            existente.setHoraFin(datos.getHoraFin());
            existente.setAula(datos.getAula());
            existente.setImagen(datos.getImagen());
            existente.setCupoMaximo(datos.getCupoMaximo());
            existente.setActivo(datos.isActivo());

            tallerRepository.save(existente);
            historialMovimientos.push("Admin edito taller: " + existente.getNombreTaller());
            return "Taller actualizado correctamente";
        }
    }

    private String normalizarImagen(String imagen) {
        return imagen == null || imagen.isBlank() ? null : imagen.trim();
    }

    public String eliminarTaller(int idTaller) {
        Inscripcion tieneActivos = inscripciones.buscar(
                i -> i.getIdTaller() == idTaller && "Confirmada".equalsIgnoreCase(i.getEstado())
        );
        if (tieneActivos != null) {
            return "No puedes eliminar un taller con alumnos inscritos activos. Edítalo y desactívalo en su lugar";
        }

        boolean eliminado = talleres.eliminar(t -> t.getIdTaller() == idTaller);
        if (!eliminado) {
            return "Taller no encontrado.";
        }
        tallerRepository.deleteById(idTaller);
        historialMovimientos.push("Admin eliminó taller #" + idTaller);
        return "Taller eliminado del sistema.";
    }


    public List<Map<String, Object>> obtenerListaAsistencia(int idTaller) {
        ListaEnlazada<Inscripcion> inscritosTaller = inscripciones.filtrar(
                i -> i.getIdTaller() == idTaller && "Confirmada".equalsIgnoreCase(i.getEstado())
        );
        List<Map<String, Object>> lista = new ArrayList<>();

        for (Inscripcion inscripcion : inscritosTaller.toList()) {
            Estudiante estudiante = estudianteRepository.findById(inscripcion.getIdEstudiante()).orElse(null);
            Map<String, Object> fila = new HashMap<>();
            fila.put("folio", inscripcion.getFolio());
            fila.put("matricula", estudiante != null ? estudiante.getMatricula() : "N/A");
            fila.put("nombre", estudiante != null ? estudiante.getNombre() : "Desconocido");
            fila.put("gradoGrupo", estudiante != null ? estudiante.getGradoGrupo() : "N/A");
            lista.add(fila);
        }
        return lista;
    }

    // Métodos para consultar la Pila (LIFO) y la Cola (FIFO)
    public List<String> obtenerHistorial() {
        return historialMovimientos.toList();
    }

    public List<String> obtenerColaEspera() {
        return colaEspera.toList();
    }

    public String atenderSiguienteEnCola() {
        String atendido = colaEspera.desencolar();
        if (atendido == null) {
            return "La cola de espera está vacia.";
        }
        historialMovimientos.push("Atendido en cola de espera: " + atendido);
        return "Turno atendido -> " + atendido;
    }
}