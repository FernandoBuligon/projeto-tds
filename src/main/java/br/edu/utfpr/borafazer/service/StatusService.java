package br.edu.utfpr.borafazer.service;

import br.edu.utfpr.borafazer.dto.StatusResponse;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class StatusService {

    private final JdbcTemplate jdbcTemplate;

    public StatusService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public StatusResponse consultar() {
        try {
            Integer resultado = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return new StatusResponse("BoraFazer", Integer.valueOf(1).equals(resultado) ? "UP" : "DOWN", "MySQL");
        } catch (DataAccessException exception) {
            return new StatusResponse("BoraFazer", "DOWN", "MySQL");
        }
    }
}
