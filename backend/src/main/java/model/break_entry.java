package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Linha da tabela break_entry. */
public class break_entry {

    private Integer id;
    private int userId;
    private break_category category;
    private LocalDateTime startedAt;
    private int durationSec;
    private BigDecimal calculatedValue;

    /** Registro novo (ainda sem id). */
    public break_entry(int userId, break_category category, LocalDateTime startedAt,
                       int durationSec, BigDecimal calculatedValue) {
        this(null, userId, category, startedAt, durationSec, calculatedValue);
    }

    /** Registro vindo do banco. */
    public break_entry(Integer id, int userId, break_category category, LocalDateTime startedAt,
                       int durationSec, BigDecimal calculatedValue) {
        this.id = id;
        this.userId = userId;
        setCategory(category);
        setStartedAt(startedAt);
        setDurationSec(durationSec);
        this.calculatedValue = calculatedValue == null ? BigDecimal.ZERO : calculatedValue;
    }

    /** Cria um registro já com o valor calculado a partir do salário do usuário. */
    public static break_entry of(app_user user, break_category category,
                                 LocalDateTime startedAt, int durationSec) {
        if (user.getId() == null) {
            throw new IllegalArgumentException("Usuário precisa ser salvo antes de registrar pausas");
        }
        return new break_entry(user.getId(), category, startedAt, durationSec,
                user.valueForSeconds(durationSec));
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public break_category getCategory() { return category; }
    public void setCategory(break_category category) {
        if (category == null) {
            throw new IllegalArgumentException("Categoria é obrigatória");
        }
        this.category = category;
    }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) {
        if (startedAt == null) {
            throw new IllegalArgumentException("Data/hora de início é obrigatória");
        }
        this.startedAt = startedAt;
    }

    public int getDurationSec() { return durationSec; }
    public void setDurationSec(int durationSec) {
        if (durationSec <= 0) {
            throw new IllegalArgumentException("Duração deve ser > 0 segundos");
        }
        this.durationSec = durationSec;
    }

    public BigDecimal getCalculatedValue() { return calculatedValue; }
    public void setCalculatedValue(BigDecimal calculatedValue) { this.calculatedValue = calculatedValue; }

    @Override
    public String toString() {
        return "BreakEntry{id=" + id + ", userId=" + userId + ", category=" + category.getLabel()
                + ", startedAt=" + startedAt + ", durationSec=" + durationSec
                + ", calculatedValue=" + calculatedValue + "}";
    }
}
