package farmastock.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import farmastock.repository.LoteRepository;
import farmastock.repository.ProductoRepository;

@RestController
@RequestMapping("/api/panel")
public class PanelRestController {

    private final ProductoRepository productoRepository;
    private final LoteRepository loteRepository;

    public PanelRestController(ProductoRepository productoRepository, LoteRepository loteRepository) {
        this.productoRepository = productoRepository;
        this.loteRepository = loteRepository;
    }

    @GetMapping
    public Map<String, Long> obtenerResumen() {
        return Map.of(
            "totalProductos", productoRepository.count(),
            "totalLotes", loteRepository.count()
        );
    }
}