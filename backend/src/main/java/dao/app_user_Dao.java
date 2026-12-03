package dao;

import config.ConnectionFactory;
import model.app_user;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class app_user_Dao implements CrudDao<app_user, Integer> {

    private static final String COLUMNS =
            "id, name, email, password_hash, monthly_salary, monthly_hours";

    @Override
    public app_user create(app_user entidade) throws SQLException {
        String sql = "INSERT INTO app_user (name, email, password_hash, monthly_salary, monthly_hours) "
                + "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            bindFields(ps, entidade);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    entidade.setId(keys.getInt(1));
                }
            }
        }
        return entidade;
    }

    @Override
    public Optional<app_user> findById(Integer id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM app_user WHERE id = ?";

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    /** Busca por e-mail (útil para o login). */
    public Optional<app_user> findByEmail(String email) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM app_user WHERE email = ?";

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<app_user> listAll() throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM app_user ORDER BY id";
        List<app_user> users = new ArrayList<>();

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                users.add(map(rs));
            }
        }
        return users;
    }

    @Override
    public boolean update(app_user entidade) throws SQLException {
        if (entidade.getId() == null) {
            throw new IllegalArgumentException("Não é possível atualizar um usuário sem id");
        }
        String sql = "UPDATE app_user SET name = ?, email = ?, password_hash = ?, "
                + "monthly_salary = ?, monthly_hours = ? WHERE id = ?";

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            bindFields(ps, entidade);
            ps.setInt(6, entidade.getId());
            return ps.executeUpdate() > 0;
        }
    }

    /** Apaga o usuário e, por causa do ON DELETE CASCADE, todas as pausas dele. */
    @Override
    public boolean delete(Integer id) throws SQLException {
        String sql = "DELETE FROM app_user WHERE id = ?";

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** Preenche os parâmetros de 1 a 5 */
    private void bindFields(PreparedStatement ps, app_user user) throws SQLException {
        ps.setString(1, user.getName());
        ps.setString(2, user.getEmail());
        ps.setString(3, user.getPasswordHash());
        ps.setBigDecimal(4, user.getMonthlySalary());
        ps.setBigDecimal(5, user.getMonthlyHours());
    }

    private app_user map(ResultSet rs) throws SQLException {
        return new app_user(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getBigDecimal("monthly_salary"),
                rs.getBigDecimal("monthly_hours"));
    }
}
