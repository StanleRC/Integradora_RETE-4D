package mx.edu.utez.rete.controller;

import mx.edu.utez.rete.model.Taller;
import mx.edu.utez.rete.service.TallerService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/talleres")
@CrossOrigin(origins = "*")
public class InscripcionController {

    private final TallerService tallerService;

    public InscripcionController(TallerService tallerService) {
        this.tallerService = tallerService;
    }

    @GetMapping("/mis-inscripciones")
    public List<Map<String, Object>> misInscripciones(@RequestParam int idEstudiante) {
        return tallerService.obtenerInscripcionesAlumno(idEstudiante);
    }

    @PostMapping("/cancelar")
    public Map<String, String> cancelar(@RequestParam int idInscripcion, @RequestParam int idEstudiante) {
        String resultado = tallerService.cancelarInscripcion(idInscripcion, idEstudiante);
        return Map.of("mensaje", resultado);
    }

    @GetMapping("/{idTaller}")
    public org.springframework.http.ResponseEntity<Taller> obtenerPorId(@PathVariable int idTaller) {
        Taller taller = tallerService.buscarTallerPorIdBinario(idTaller);
        if (taller == null) {
            return org.springframework.http.ResponseEntity.notFound().build();
        }
        return org.springframework.http.ResponseEntity.ok(taller);
    }

    @GetMapping("/historial")
    public List<String> verHistorial() {
        return tallerService.obtenerHistorial();
    }

    @GetMapping("/cola-espera")
    public List<String> verColaEspera() {
        return tallerService.obtenerColaEspera();
    }

    @PostMapping("/cola-espera/atender")
    public Map<String, String> atenderCola() {
        return Map.of("mensaje", tallerService.atenderSiguienteEnCola());
    }
}