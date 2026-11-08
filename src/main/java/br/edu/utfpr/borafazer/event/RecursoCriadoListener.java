package br.edu.utfpr.borafazer.event;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Component
public class RecursoCriadoListener {
    @EventListener
    public void aoCriar(RecursoCriadoEvent evento) {
        String location = ServletUriComponentsBuilder.fromCurrentRequestUri()
            .path("/{id}").buildAndExpand(evento.id()).toUriString();
        evento.resposta().setHeader("Location", location);
    }
}
