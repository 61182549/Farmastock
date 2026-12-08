
package farmastock.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import farmastock.model.Farmacia;
import farmastock.service.FarmaciaService;

@RestController
@RequestMapping("/api/farmacias")
public class FarmaciaRestController {

    private final FarmaciaService farmaciaService;

    public FarmaciaRestController(FarmaciaService farmaciaService) {
        this.farmaciaService = farmaciaService;
    }

    @GetMapping
    public List<Farmacia> listar() {
        return farmaciaService.listar();
    }
}
