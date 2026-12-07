package co.edu.unicauca.saberpro.users.application.dto;

import java.time.Instant;

public record LoginAuditSearch(String login, Boolean success, Instant from, Instant to) {
}
