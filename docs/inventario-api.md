# Inventario con traducciones y API REST

El módulo reutiliza `I18nConfig` y la configuración de mensajes del proyecto.
Los archivos `inventario.properties`, `inventario_en.properties` e
`inventario_de.properties` están guardados en UTF-8 y contienen las mismas claves.
En Eclipse, comprobar **Properties > Resource > Text file encoding > UTF-8**
al abrir estos archivos.

## Revisar los idiomas

Con la aplicación iniciada, abrir:

- Español: `/inventario?lang=es`
- Inglés: `/inventario?lang=en`
- Alemán: `/inventario?lang=de`

El idioma se conserva en la sesión. Se traducen lista, formulario, títulos,
estados, confirmación de eliminación, validaciones y errores de negocio.
Los nombres de productos y códigos introducidos por el usuario se conservan.

## API REST

| Método | Ruta | Respuesta correcta |
| --- | --- | --- |
| GET | `/api/inventario` | 200, lista JSON |
| GET | `/api/inventario/{id}` | 200, lote JSON |
| POST | `/api/inventario` | 201, lote creado y cabecera Location |
| PUT | `/api/inventario/{id}` | 200, lote actualizado |
| DELETE | `/api/inventario/{id}` | 204, sin contenido |

Para POST y PUT, usar `Content-Type: application/json` y un producto que ya exista:

```json
{
  "producto": { "idProducto": 1 },
  "codigo": "LOTE-2026-001",
  "fechaVencimiento": "2027-12-31",
  "cantidad": 40
}
```

El alta genera su propio identificador; en actualización manda el identificador
de la URL. El servicio recupera el producto de la base, sin modificarlo con los
datos anidados recibidos. La cantidad debe ser un entero no negativo; código,
producto y fecha son obligatorios. Se permiten lotes vencidos para reflejar el
inventario real.

Los identificadores de lote ausentes devuelven 404. Los datos inválidos o un
producto inexistente devuelven 400. Un código repetido para el mismo producto
devuelve 409. Los errores de validación se devuelven en `errores` (lista) y los
de negocio en `error` (texto). Se puede añadir `?lang=en` o `?lang=de` para
traducir estos mensajes. Los errores de JSON mal formado usan la respuesta 400
estándar de Spring.

## Pruebas

Con Java 25 y Maven, ejecutar `mvn -B verify`. Las pruebas usan H2 en memoria y
no requieren MySQL. `InventarioRestI18nTests` cubre el CRUD REST, códigos HTTP,
validación, duplicados, conservación del producto, traducción en tres idiomas,
persistencia del idioma en sesión y paridad de claves UTF-8. También se conserva
la suite anterior del CRUD web.
