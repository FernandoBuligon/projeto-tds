package br.edu.utfpr.borafazer.event;

import jakarta.servlet.http.HttpServletResponse;

public record RecursoCriadoEvent(HttpServletResponse resposta, Long id) { }
