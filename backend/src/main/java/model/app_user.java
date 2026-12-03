package model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Linha da tabela app_user. */
public class app_user {

    public static final BigDecimal DEFAULT_MONTHLY_HOURS = new BigDecimal("176");
    private static final BigDecimal SECONDS_PER_HOUR = new BigDecimal("3600");

    private Integer id;               // null enquanto não foi salvo
    private String name;
    private String email;
    private String passwordHash;
    private BigDecimal monthlySalary;
    private BigDecimal monthlyHours;

    /** Usuário novo (ainda sem id). */
    public app_user(String name, String email, String passwordHash,
                   BigDecimal monthlySalary, BigDecimal monthlyHours) {
        this(null, name, email, passwordHash, monthlySalary, monthlyHours);
    }

    /** Usuário vindo do banco. */
    public app_user(Integer id, String name, String email, String passwordHash,
                   BigDecimal monthlySalary, BigDecimal monthlyHours) {
        this.id = id;
        setName(name);
        this.email = email;
        this.passwordHash = passwordHash;
        setMonthlySalary(monthlySalary);
        setMonthlyHours(monthlyHours);
    }

    /** Valor da hora de trabalho (salário / horas do mês). */
    public BigDecimal hourlyRate() {
        return monthlySalary.divide(monthlyHours, 6, RoundingMode.HALF_UP);
    }

    /** Quanto uma pausa de {@code durationSec} segundos "custou" para a empresa. */
    public BigDecimal valueForSeconds(int durationSec) {
        return monthlySalary
                .multiply(BigDecimal.valueOf(durationSec))
                .divide(monthlyHours.multiply(SECONDS_PER_HOUR), 2, RoundingMode.HALF_UP);
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório");
        }
        this.name = name.trim();
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public BigDecimal getMonthlySalary() { return monthlySalary; }
    public void setMonthlySalary(BigDecimal monthlySalary) {
        if (monthlySalary == null || monthlySalary.signum() < 0) {
            throw new IllegalArgumentException("Salário mensal deve ser >= 0");
        }
        this.monthlySalary = monthlySalary;
    }

    public BigDecimal getMonthlyHours() { return monthlyHours; }
    public void setMonthlyHours(BigDecimal monthlyHours) {
        if (monthlyHours == null || monthlyHours.signum() <= 0) {
            throw new IllegalArgumentException("Horas mensais devem ser > 0");
        }
        this.monthlyHours = monthlyHours;
    }

    @Override
    public String toString() {
        // passwordHash fica de fora de propósito
        return "AppUser{id=" + id + ", name='" + name + "', email='" + email
                + "', monthlySalary=" + monthlySalary + ", monthlyHours=" + monthlyHours + "}";
    }
}
