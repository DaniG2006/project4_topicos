package mx.edu.inscripciones;

public record AppUser(long id, String username, AppRole role, boolean active) {
    public boolean isAdministrator() {
        return role == AppRole.ADMINISTRADOR;
    }
}
