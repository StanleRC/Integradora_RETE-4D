package mx.edu.utez.rete;

import mx.edu.utez.rete.controller.TallerController;
import mx.edu.utez.rete.model.Taller;
import mx.edu.utez.rete.service.TallerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TallerController.class)
class TallerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TallerService tallerService;

    @Test
    void registrarTallerSinInscritosActualesRespondeMensaje() throws Exception {
        when(tallerService.guardarTaller(any(Taller.class))).thenReturn("Taller creado correctamente");

        String json = """
                {
                  "idTaller": null,
                  "nombreTaller": "Taller de Robotica",
                  "instructor": "Coordinador de Talleres",
                  "dia": "Lunes",
                  "horaInicio": "14:00",
                  "horaFin": "16:00",
                  "aula": "Lab 1",
                  "cupoMaximo": 20,
                  "descripcion": "Desc",
                  "imagen": null,
                  "activo": true
                }
                """;

        mockMvc.perform(post("/api/talleres/admin/guardar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Taller creado correctamente"));
    }

    @Test
    void editarTallerSinInscritosActualesRespondeMensaje() throws Exception {
        when(tallerService.guardarTaller(any(Taller.class))).thenReturn("Taller actualizado correctamente");

        String json = """
                {
                  "idTaller": 1,
                  "nombreTaller": "Voleibol Avanzado",
                  "instructor": "Prof. Carlos",
                  "dia": "Lunes",
                  "horaInicio": "14:00",
                  "horaFin": "16:00",
                  "aula": "Cancha 1",
                  "cupoMaximo": 25,
                  "descripcion": "Entrenamiento",
                  "imagen": "/img/talleres/Voli.png",
                  "activo": true
                }
                """;

        mockMvc.perform(post("/api/talleres/admin/guardar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Taller actualizado correctamente"));
    }

    @Test
    void guardarTallerConEstadoCupoExtraRespondeMensaje() throws Exception {
        when(tallerService.guardarTaller(any(Taller.class))).thenReturn("Taller actualizado correctamente");

        String json = """
                {
                  "idTaller": 1,
                  "nombreTaller": "Voleibol",
                  "descripcion": "Entrenamiento",
                  "instructor": "Prof. Carlos",
                  "dia": "Lunes",
                  "horaInicio": "14:00:00",
                  "horaFin": "16:00:00",
                  "aula": "Cancha 1",
                  "imagen": "/img/talleres/Voli.png",
                  "cupoMaximo": 20,
                  "inscritosActuales": 16,
                  "activo": false,
                  "estadoCupo": "libre"
                }
                """;

        mockMvc.perform(post("/api/talleres/admin/guardar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Taller actualizado correctamente"));
    }
}
