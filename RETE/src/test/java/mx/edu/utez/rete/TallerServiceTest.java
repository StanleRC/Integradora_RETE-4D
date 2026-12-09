package mx.edu.utez.rete;

import mx.edu.utez.rete.model.Taller;
import mx.edu.utez.rete.repository.EstudianteRepository;
import mx.edu.utez.rete.repository.InscripcionRepository;
import mx.edu.utez.rete.repository.TallerRepository;
import mx.edu.utez.rete.service.TallerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TallerServiceTest {

    @Mock
    private TallerRepository tallerRepository;
    @Mock
    private InscripcionRepository inscripcionRepository;
    @Mock
    private EstudianteRepository estudianteRepository;

    private TallerService tallerService;

    @BeforeEach
    void setUp() {
        Taller existente = new Taller(1, "Voleibol", "Entrenamiento", "Prof. Carlos", "Lunes",
                LocalTime.of(14, 0), LocalTime.of(16, 0), "Cancha 1", null, 20, 5, true);
        when(tallerRepository.count()).thenReturn(1L);
        when(tallerRepository.findAll()).thenReturn(List.of(existente));
        when(inscripcionRepository.findAll()).thenReturn(List.of());

        tallerService = new TallerService(tallerRepository, inscripcionRepository, estudianteRepository);
        tallerService.inicializarDatos();
    }

    @Test
    void crearYEditarTallerFuncionanCorrectamente() {
        Taller nuevo = new Taller(null, "Ajedrez", "Estrategia", "Mtra. Ana", "Martes",
                LocalTime.of(10, 0), LocalTime.of(12, 0), "Aula 3", null, 15, 0, true);
        when(tallerRepository.save(any(Taller.class))).thenAnswer(inv -> {
            Taller t = inv.getArgument(0);
            if (t.getIdTaller() == null) t.setIdTaller(2);
            return t;
        });

        String resCrear = tallerService.guardarTaller(nuevo);
        assertEquals("Taller creado correctamente", resCrear);
        assertEquals(2, tallerService.obtenerTodosParaAdmin().size());

        Taller editado = new Taller(2, "Ajedrez Avanzado", "Torneos", "Mtra. Ana", "Martes",
                LocalTime.of(10, 0), LocalTime.of(12, 0), "Aula 4", null, 18, 0, true);
        String resEditar = tallerService.guardarTaller(editado);
        assertEquals("Taller actualizado correctamente", resEditar);
        assertEquals("Ajedrez Avanzado", tallerService.buscarTallerPorIdBinario(2).getNombreTaller());
    }

    @Test
    void desactivarTallerConCruceNoFalla() {
        Taller otroActivo = new Taller(2, "Futbol", "Torneo", "Prof. Carlos", "Lunes",
                LocalTime.of(14, 0), LocalTime.of(16, 0), "Cancha 2", null, 20, 0, false);
        when(tallerRepository.save(any(Taller.class))).thenAnswer(inv -> inv.getArgument(0));

        // Editar taller 1 para desactivarlo aunque exista otro taller en horario similar
        Taller desactivar = new Taller(1, "Voleibol", "Entrenamiento", "Prof. Carlos", "Lunes",
                LocalTime.of(14, 0), LocalTime.of(16, 0), "Cancha 1", null, 20, 5, false);
        String res = tallerService.guardarTaller(desactivar);
        assertEquals("Taller actualizado correctamente", res);
        assertFalse(tallerService.buscarTallerPorIdBinario(1).isActivo());
    }

    @Test
    void validarCamposObligatoriosSinNpe() {
        Taller incompleto = new Taller();
        incompleto.setCupoMaximo(10);
        String res = tallerService.guardarTaller(incompleto);
        assertTrue(res.contains("obligatorios"));
    }
}
