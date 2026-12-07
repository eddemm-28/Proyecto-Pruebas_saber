package co.edu.unicauca.saberpro.users.application.dto;

import co.edu.unicauca.saberpro.users.domain.model.Role;
import co.edu.unicauca.saberpro.users.domain.model.UserStatus;

public record UserSearch(Role role, UserStatus status, String text) {
}
