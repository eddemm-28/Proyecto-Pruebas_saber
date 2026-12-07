package co.edu.unicauca.saberpro.users.application.dto;

import co.edu.unicauca.saberpro.users.domain.model.UserAccount;

public record LoginResult(UserAccount user, TokenPair tokens) {
}
