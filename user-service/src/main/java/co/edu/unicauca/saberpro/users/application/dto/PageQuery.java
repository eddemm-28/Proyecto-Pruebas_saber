package co.edu.unicauca.saberpro.users.application.dto;

public record PageQuery(int page, int size) {
    public PageQuery {
        page = Math.max(page, 0);
        size = Math.min(Math.max(size, 1), 200);
    }
}
