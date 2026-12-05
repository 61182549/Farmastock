package farmastock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import farmastock.model.Producto;
import farmastock.repository.LoteRepository;
import farmastock.repository.ProductoRepository;

@SpringBootTest
@AutoConfigureMockMvc
class InventarioRestI18nTests {
    @Autowired MockMvc mvc;
    @Autowired LoteRepository lotes;
    @Autowired ProductoRepository productos;
    private Long productoId;

    @BeforeEach
    void preparar() {
        lotes.deleteAll();
        productos.deleteAll();
        Producto producto = new Producto();
        producto.setCodigo("PRUEBA");
        producto.setNombre("Producto de prueba");
        productoId = productos.saveAndFlush(producto).getIdProducto();
    }

    private String datos(String codigo, int cantidad, Long idProducto) {
        return """
            {"idLote":999999,"codigo":"%s","cantidad":%d,"fechaVencimiento":"2030-12-31",
             "producto":{"idProducto":%d,"nombre":"No debe sobrescribir el producto"}}
            """.formatted(codigo, cantidad, idProducto);
    }

    @Test
    void crudRestConProductoExistente() throws Exception {
        mvc.perform(get("/api/inventario")).andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(post("/api/inventario").contentType(MediaType.APPLICATION_JSON).content(datos("API-1", 20, productoId)))
            .andExpect(status().isCreated()).andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.producto.nombre").value("Producto de prueba"));
        Long id = lotes.findAll().getFirst().getIdLote();
        assertThat(id).isNotEqualTo(999999L);
        mvc.perform(get("/api/inventario/{id}", id)).andExpect(status().isOk()).andExpect(jsonPath("$.cantidad").value(20));
        mvc.perform(put("/api/inventario/{id}", id).contentType(MediaType.APPLICATION_JSON).content(datos("API-1", 7, productoId)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.idLote").value(id.intValue()))
            .andExpect(jsonPath("$.cantidad").value(7));
        mvc.perform(delete("/api/inventario/{id}", id)).andExpect(status().isNoContent());
        assertThat(lotes.count()).isZero();
        assertThat(productos.findById(productoId).orElseThrow().getNombre()).isEqualTo("Producto de prueba");
    }

    @Test
    void devuelve404ParaIdsAusentes() throws Exception {
        mvc.perform(get("/api/inventario/999999")).andExpect(status().isNotFound());
        mvc.perform(put("/api/inventario/999999").contentType(MediaType.APPLICATION_JSON).content(datos("API", 1, productoId)))
            .andExpect(status().isNotFound());
        mvc.perform(delete("/api/inventario/999999")).andExpect(status().isNotFound());
    }

    @Test
    void rechazaDatosInvalidosYJsonIncorrecto() throws Exception {
        mvc.perform(post("/api/inventario").param("lang", "en").contentType(MediaType.APPLICATION_JSON).content(datos(" ", -1, productoId)))
            .andExpect(status().isBadRequest()).andExpect(content().string(containsString("The quantity cannot be negative")));
        mvc.perform(post("/api/inventario").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/inventario").contentType(MediaType.APPLICATION_JSON).content("{malformed"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/inventario").param("lang", "de").contentType(MediaType.APPLICATION_JSON).content(datos("API", 1, 999999L)))
            .andExpect(status().isBadRequest()).andExpect(content().string(containsString("Ein vorhandenes Produkt auswählen")));
        assertThat(lotes.count()).isZero();
    }

    @Test
    void duplicadosDevuelven409SinCambiarElLote() throws Exception {
        mvc.perform(post("/api/inventario").contentType(MediaType.APPLICATION_JSON).content(datos("API", 5, productoId)))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/inventario").param("lang", "en").contentType(MediaType.APPLICATION_JSON).content(datos(" API ", 99, productoId)))
            .andExpect(status().isConflict()).andExpect(content().string(containsString("This batch code already exists")));
        assertThat(lotes.findAll()).hasSize(1);
        assertThat(lotes.findAll().getFirst().getCantidad()).isEqualTo(5);
    }

    @Test
    void vistasYValidacionesEnTresIdiomasConSesion() throws Exception {
        String[][] idiomas = {{"es", "Inventario y lotes", "Nuevo lote", "La cantidad no puede ser negativa"},
            {"en", "Inventory and batches", "New batch", "The quantity cannot be negative"},
            {"de", "Bestand und Chargen", "Neue Charge", "Die Menge darf nicht negativ sein"}};
        for (String[] idioma : idiomas) {
            MockHttpSession sesion = new MockHttpSession();
            mvc.perform(get("/inventario").param("lang", idioma[0]).session(sesion))
                .andExpect(status().isOk()).andExpect(content().string(containsString("<h1>" + idioma[1] + "</h1>")))
                .andExpect(content().string(not(containsString("??inventario."))));
            mvc.perform(get("/inventario/nuevo").session(sesion)).andExpect(status().isOk())
                .andExpect(content().string(containsString(idioma[2])));
            mvc.perform(post("/inventario/guardar").session(sesion).param("codigo", "L1")
                .param("cantidad", "-1").param("fechaVencimiento", "2030-12-31").param("producto.idProducto", productoId.toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString(idioma[3])));
        }
    }

    @Test
    void traduceErroresDeConversionYReglasDeNegocio() throws Exception {
        mvc.perform(post("/inventario/guardar").param("lang", "en").param("codigo", "L1")
            .param("cantidad", "abc").param("fechaVencimiento", "incorrecta").param("producto.idProducto", productoId.toString()))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Enter a valid integer")))
            .andExpect(content().string(containsString("Enter a valid date")));
        mvc.perform(post("/inventario/guardar").param("lang", "de").param("codigo", "L1")
            .param("cantidad", "1").param("fechaVencimiento", "2030-12-31").param("producto.idProducto", "999999"))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Ein vorhandenes Produkt auswählen")));
    }

    @Test
    void archivosUtf8TienenLasMismasClaves() throws Exception {
        Properties original = cargar("");
        for (String sufijo : new String[]{"_en", "_de"}) {
            Properties traducido = cargar(sufijo);
            assertThat(traducido.keySet()).isEqualTo(original.keySet());
            assertThat(traducido.values()).allMatch(valor -> !valor.toString().isBlank());
        }
        assertThat(cargar("_de").getProperty("inventario.eliminar")).isEqualTo("Löschen");
    }

    private Properties cargar(String sufijo) throws Exception {
        Properties properties = new Properties();
        try (var stream = getClass().getResourceAsStream("/i18n/inventario" + sufijo + ".properties")) {
            properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        return properties;
    }
}
