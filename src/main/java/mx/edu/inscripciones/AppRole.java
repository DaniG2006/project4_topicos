package mx.edu.inscripciones;

public enum AppRole {
    ADMINISTRADOR("Administrador"),
    CAPTURISTA("Capturista");

    private final String label;

    AppRole(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
