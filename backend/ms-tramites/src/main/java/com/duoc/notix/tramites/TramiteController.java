package com.duoc.notix.tramites;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tramites")
public class TramiteController {
    private static final int MAX_PDF = 5 * 1024 * 1024;
    private static final int MAX_BASE64 = ((MAX_PDF + 2) / 3) * 4;

    private final TramiteRepository tramites;
    private final DocumentoRepository documentos;

    public TramiteController(TramiteRepository tramites, DocumentoRepository documentos) {
        this.tramites = tramites;
        this.documentos = documentos;
    }

    public record Adjunto(
        @NotBlank @Size(max = 180) String nombre,
        @NotBlank @Size(max = MAX_BASE64) String contenidoBase64
    ) {}
    public record Crear(
        @NotBlank @Size(max = 255) String tipo_tramite,
        @NotBlank @Size(max = 2000) String descripcion,
        @Valid Adjunto documento
    ) {}
    public record CambiarEstado(
        @NotBlank String estado,
        @Size(max = 1000) String observacion,
        boolean legibilidadConfirmada
    ) {}
    public record Reenviar(
        @NotBlank @Size(max = 2000) String descripcion,
        @NotNull @Valid Adjunto documento
    ) {}
    public record TramiteResponse(
        Long id, Long usuario_id, String tipo_tramite, String descripcion, String estado,
        String observacion, String documento_nombre, Integer documento_bytes,
        List<MovimientoTramite> historial
    ) {}

    @GetMapping
    @Transactional(readOnly = true)
    public List<TramiteResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        List<TramiteEntity> resultado = esNotario(jwt)
            ? tramites.findAllByOrderByIdDesc()
            : tramites.findByUsuarioIdOrderByIdDesc(idUsuario(jwt));
        return resultado.stream().map(this::respuesta).toList();
    }

    @GetMapping("/{id}/documento")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> descargar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        TramiteEntity tramite = tramites.findById(id).orElseThrow(TramiteController::noEncontrado);
        if (!esNotario(jwt)) exigirDueño(jwt, tramite);
        DocumentoTramite documento = documentos.findById(id).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El trámite no tiene un PDF guardado.")
        );
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .cacheControl(CacheControl.noStore())
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                .filename(tramite.getDocumentoNombre(), StandardCharsets.UTF_8).build().toString())
            .body(documento.getContenido());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public TramiteResponse crear(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Crear datos) {
        exigirPersona(jwt);
        TramiteEntity tramite = new TramiteEntity();
        tramite.setUsuarioId(idUsuario(jwt));
        tramite.setTipoTramite(datos.tipo_tramite().trim());
        tramite.setDescripcion(datos.descripcion().trim());
        tramite.setEstado("Pendiente");
        tramite.registrarMovimiento();
        tramites.save(tramite);
        if (datos.documento() != null) guardarDocumento(tramite, datos.documento());
        return respuesta(tramite);
    }

    @PutMapping("/{id}")
    @Transactional
    public TramiteResponse resolver(@AuthenticationPrincipal Jwt jwt,
                                    @PathVariable Long id,
                                    @Valid @RequestBody CambiarEstado datos) {
        if (!esNotario(jwt)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el notario puede revisar trámites.");
        }
        TramiteEntity tramite = buscarParaModificar(id);
        if (!"Pendiente".equals(tramite.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El trámite ya fue revisado.");
        }
        if ("Aprobado".equals(datos.estado())) {
            if (tramite.getDocumentoNombre() != null && !datos.legibilidadConfirmada()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Confirma la legibilidad del PDF para aprobar.");
            }
            tramite.setObservacion(null);
        } else if ("Devuelto".equals(datos.estado())) {
            if (datos.observacion() == null || datos.observacion().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escribe el motivo de devolución.");
            }
            tramite.setObservacion(datos.observacion().trim());
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado no permitido.");
        }
        tramite.setEstado(datos.estado());
        tramite.registrarMovimiento();
        return respuesta(tramite);
    }

    @PutMapping("/{id}/reenvio")
    @Transactional
    public TramiteResponse reenviar(@AuthenticationPrincipal Jwt jwt,
                                    @PathVariable Long id,
                                    @Valid @RequestBody Reenviar datos) {
        exigirPersona(jwt);
        TramiteEntity tramite = buscarParaModificar(id);
        exigirDueño(jwt, tramite);
        if (!"Devuelto".equals(tramite.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo puedes corregir trámites devueltos.");
        }
        guardarDocumento(tramite, datos.documento());
        tramite.setDescripcion(datos.descripcion().trim());
        tramite.setEstado("Pendiente");
        tramite.setObservacion(null);
        tramite.registrarMovimiento();
        return respuesta(tramite);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void eliminar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        exigirPersona(jwt);
        TramiteEntity tramite = buscarParaModificar(id);
        exigirDueño(jwt, tramite);
        if ("Aprobado".equals(tramite.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Los trámites aprobados se conservan.");
        }
        if (tramite.getDocumentoNombre() != null) documentos.deleteById(id);
        tramites.delete(tramite);
    }

    private void guardarDocumento(TramiteEntity tramite, Adjunto adjunto) {
        String nombre = adjunto.nombre().trim();
        if (nombre.contains("/") || nombre.contains("\\") || nombre.chars().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del archivo no es válido.");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(adjunto.contenidoBase64());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El contenido del PDF no es válido.");
        }
        if (bytes.length < 5 || bytes.length > MAX_PDF
                || !"%PDF-".equals(new String(bytes, 0, 5, StandardCharsets.US_ASCII))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adjunta un PDF válido de hasta 5 MB.");
        }
        var existente = documentos.findById(tramite.getId());
        existente.ifPresentOrElse(
            documento -> documento.reemplazar(bytes),
            () -> documentos.save(new DocumentoTramite(tramite, bytes))
        );
        tramite.setDocumento(nombre, bytes.length);
    }

    private void exigirPersona(Jwt jwt) {
        if (!"Persona".equals(jwt.getClaimAsString("rol"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo una cuenta Persona puede hacer esta acción.");
        }
    }

    private void exigirDueño(Jwt jwt, TramiteEntity tramite) {
        if (!tramite.getUsuarioId().equals(idUsuario(jwt))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Este trámite pertenece a otra cuenta.");
        }
    }

    private boolean esNotario(Jwt jwt) { return "Notario".equals(jwt.getClaimAsString("rol")); }
    private Long idUsuario(Jwt jwt) { return ((Number) jwt.getClaim("uid")).longValue(); }

    private TramiteEntity buscarParaModificar(Long id) {
        return tramites.buscarParaModificar(id).orElseThrow(TramiteController::noEncontrado);
    }

    private static ResponseStatusException noEncontrado() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el trámite.");
    }

    private TramiteResponse respuesta(TramiteEntity t) {
        return new TramiteResponse(t.getId(), t.getUsuarioId(), t.getTipoTramite(), t.getDescripcion(),
            t.getEstado(), t.getObservacion(), t.getDocumentoNombre(), t.getDocumentoBytes(),
            List.copyOf(t.getHistorial()));
    }
}
