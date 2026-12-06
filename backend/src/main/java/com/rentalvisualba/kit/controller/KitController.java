package com.rentalvisualba.kit.controller;
import com.rentalvisualba.kit.dto.*;
import com.rentalvisualba.kit.service.KitService;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/kits")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'RECEPCIONISTA')")
public class KitController {
    private final KitService service;
    public KitController(KitService service) { this.service = service; }
    @GetMapping public List<KitResponse> list() { return service.list(); }
    @GetMapping("/{id}") public KitResponse get(@PathVariable UUID id) { return service.get(id); }
    @PostMapping @PreAuthorize("hasRole('ADMINISTRADOR')") @ResponseStatus(HttpStatus.CREATED) public KitResponse create(@Valid @RequestBody KitRequests.Create request) { return service.create(request); }
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") public KitResponse update(@PathVariable UUID id, @Valid @RequestBody KitRequests.Update request) { return service.update(id, request); }
    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMINISTRADOR')") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable UUID id) { service.delete(id); }
}
