package model;

/**
 * Categorias aceitas pelo CHECK da tabela break_entry.
 * O banco guarda o rótulo (label), não o nome do enum.
 */
public enum break_category {
    CAFE("Café"),
    CAGADA_REMUNERADA("Cagada remunerada"),
    CONVERSINHA_PARALELA("Conversinha paralela");

    private final String label;

    break_category(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static break_category fromLabel(String label) {
        for (break_category category : values()) {
            if (category.label.equals(label)) {
                return category;
            }
        }
        throw new IllegalArgumentException("Categoria desconhecida: " + label);
    }
}
