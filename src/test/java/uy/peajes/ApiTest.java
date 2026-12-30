package uy.peajes;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ApiTest {

    private static final String PROPIETARIO = "/api/admin/propietarios/23456789";

    @Autowired
    private MockMvc mvc;

    private final MockHttpSession sesion = new MockHttpSession();

    private ResultActions enviar(MockHttpServletRequestBuilder pedido, String json) throws Exception {
        return mvc.perform(pedido.session(sesion).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions pedir(MockHttpServletRequestBuilder pedido) throws Exception {
        return mvc.perform(pedido.session(sesion));
    }

    private ResultActions ingresar(String rol, String cedula, String password) throws Exception {
        return enviar(post("/api/acceso/" + rol), "{\"cedula\":\"" + cedula + "\",\"password\":\"" + password + "\"}");
    }

    private ResultActions transitar(String puesto, String matricula, String fecha) throws Exception {
        return enviar(post("/api/admin/transitos"),
                "{\"puesto\":\"" + puesto + "\",\"matricula\":\"" + matricula + "\",\"fecha\":\"" + fecha + "\"}");
    }

    @Test
    void laApiExigeSesionDelRolCorrecto() throws Exception {
        pedir(get("/api/admin/resumen")).andExpect(status().isUnauthorized());
        pedir(get("/api/admin/eventos").accept(MediaType.TEXT_EVENT_STREAM)).andExpect(status().isUnauthorized());
        ingresar("propietario", "23456789", "prop.123").andExpect(status().isNoContent());
        pedir(get("/api/propietario/tablero")).andExpect(status().isOk());
        pedir(get("/api/admin/resumen")).andExpect(status().isUnauthorized());
    }

    @Test
    void rechazaCredencialesInvalidasYUsuariosDeshabilitados() throws Exception {
        ingresar("propietario", "23456789", "mala").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Acceso denegado"));
        ingresar("propietario", "78901234", "prop.123").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Usuario deshabilitado, no puede ingresar al sistema"));
    }

    @Test
    void elAdministradorPuedeSalirYVolverAEntrar() throws Exception {
        ingresar("administrador", "12345678", "admin.123").andExpect(status().isNoContent());
        ingresar("administrador", "12345678", "admin.123").andExpect(status().isConflict());
        pedir(post("/api/acceso/administrador/salir")).andExpect(status().isNoContent());
        ingresar("administrador", "12345678", "admin.123").andExpect(status().isNoContent());
    }

    @Test
    void unTransitoSeCobraYApareceEnElTablero() throws Exception {
        ingresar("administrador", "12345678", "admin.123");
        ingresar("propietario", "23456789", "prop.123");
        transitar("Solís", "abc1234", "2025-01-06T10:00").andExpect(status().isCreated())
                .andExpect(jsonPath("$.transito.pagado").value(110))
                .andExpect(jsonPath("$.propietario.saldo").value(1890));
        pedir(get("/api/propietario/tablero"))
                .andExpect(jsonPath("$.propietario.saldo").value(1890))
                .andExpect(jsonPath("$.notificaciones", hasSize(1)));
    }

    @Test
    void informaLosErroresDelTransito() throws Exception {
        ingresar("administrador", "12345678", "admin.123");
        transitar("Solís", "NOEXISTE", "2025-01-06T10:00").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe el vehículo"));
        transitar("Solís", "LAB7032", "2025-01-06T10:00").andExpect(status().isConflict());
        transitar("Solís", "ABC1234", "2999-01-06T10:00").andExpect(status().isBadRequest());
        transitar("Solís", "ABC1234", "no-es-fecha").andExpect(status().isBadRequest());
    }

    @Test
    void asignaYQuitaBonificaciones() throws Exception {
        ingresar("administrador", "12345678", "admin.123");
        String nueva = "{\"bonificacion\":\"Frecuentes\",\"puesto\":\"Solís\"}";
        enviar(post(PROPIETARIO + "/bonificaciones"), nueva).andExpect(status().isCreated())
                .andExpect(jsonPath("$.bonificaciones", hasSize(3)));
        enviar(post(PROPIETARIO + "/bonificaciones"), nueva).andExpect(status().isConflict());
        enviar(post(PROPIETARIO + "/bonificaciones"), "{\"puesto\":\"Solís\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Debe especificar una bonificación"));
        pedir(delete(PROPIETARIO + "/bonificaciones").param("puesto", "Solís")).andExpect(status().isOk())
                .andExpect(jsonPath("$.bonificaciones", hasSize(2)));
    }

    @Test
    void deshabilitarCortaElAccesoDeUnaSesionAbierta() throws Exception {
        ingresar("administrador", "12345678", "admin.123");
        ingresar("propietario", "23456789", "prop.123");
        enviar(put(PROPIETARIO + "/estado"), "{\"estado\":\"Habilitado\"}").andExpect(status().isConflict());
        enviar(put(PROPIETARIO + "/estado"), "{\"estado\":\"Deshabilitado\"}").andExpect(status().isOk());
        pedir(get("/api/propietario/tablero")).andExpect(status().isForbidden());
    }

    @Test
    void recargaValidandoElMonto() throws Exception {
        ingresar("propietario", "23456789", "prop.123");
        enviar(post("/api/propietario/recargas"), "{\"monto\":500}").andExpect(status().isNoContent());
        enviar(post("/api/propietario/recargas"), "{\"monto\":-5}").andExpect(status().isBadRequest());
        enviar(post("/api/propietario/recargas"), "{\"monto\":50001}").andExpect(status().isBadRequest());
        pedir(get("/api/propietario/tablero")).andExpect(jsonPath("$.propietario.saldo").value(2500));
    }

    @Test
    void borraLasNotificaciones() throws Exception {
        ingresar("propietario", "23456789", "prop.123");
        pedir(delete("/api/propietario/notificaciones")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("No hay notificaciones para borrar"));
        enviar(post("/api/propietario/recargas"), "{\"monto\":500}");
        pedir(delete("/api/propietario/notificaciones")).andExpect(status().isNoContent());
    }
}
