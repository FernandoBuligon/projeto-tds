package br.edu.utfpr.borafazer.controller;

import br.edu.utfpr.borafazer.dto.StatusResponse;
import br.edu.utfpr.borafazer.service.StatusService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/status")
public class StatusController {

    private final StatusService statusService;

    public StatusController(StatusService statusService) {
        this.statusService = statusService;
    }

    @GetMapping
    public ResponseEntity<StatusResponse> consultar() {
        StatusResponse resposta = statusService.consultar();
        HttpStatus status = "UP".equals(resposta.status()) ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(resposta);
    }
}
