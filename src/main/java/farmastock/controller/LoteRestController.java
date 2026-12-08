package farmastock.controller;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import farmastock.model.Lote;
import farmastock.service.LoteService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/inventario")
public class LoteRestController {
    private final LoteService loteService;
    private final MessageSource mensajes;

    public LoteRestController(LoteService loteService, MessageSource mensajes) {
        this.loteService = loteService;
        this.mensajes = mensajes;
    }

    @GetMapping
    public List<Lote> listar() {
        return loteService.listar();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Lote> obtener(@PathVariable Long id) {
        Lote lote = loteService.buscarPorId(id);
        return lote == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(lote);
    }

    @PostMapping
    public ResponseEntity<Lote> crear(@Valid @RequestBody Lote lote) {
        lote.setIdLote(null);
        Lote guardado = loteService.guardar(lote);
        return ResponseEntity.created(URI.create("/api/inventario/" + guardado.getIdLote())).body(guardado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Lote> actualizar(@PathVariable Long id, @Valid @RequestBody Lote lote) {
        if (loteService.buscarPorId(id) == null) return ResponseEntity.notFound().build();
        lote.setIdLote(id);
        return ResponseEntity.ok(loteService.guardar(lote));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        if (loteService.buscarPorId(id) == null) return ResponseEntity.notFound().build();
        loteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> reglaInvalida(IllegalArgumentException ex, Locale locale) {
        String clave = ex.getMessage();
        int estado = "inventario.error.duplicado".equals(clave) ? 409 : 400;
        return ResponseEntity.status(estado).body(Map.of("error", mensajes.getMessage(clave, null,
            mensajes.getMessage("inventario.error.invalido", null, locale), locale)));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> conflicto(Locale locale) {
        return ResponseEntity.status(409).body(Map.of("error", mensajes.getMessage("inventario.error.conflicto", null, locale)));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, List<String>>> validacion(MethodArgumentNotValidException ex, Locale locale) {
        List<String> errores = ex.getBindingResult().getAllErrors().stream()
            .map(error -> mensajes.getMessage(error, locale)).toList();
        return ResponseEntity.badRequest().body(Map.of("errores", errores));
    }
}
