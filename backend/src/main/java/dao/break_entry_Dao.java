package dao;

import config.ConnectionFactory;
import model.break_category;
import model.break_entry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class break_entry_Dao implements CrudDao<break_entry, Integer> {

    private static final String COLUMNS =
            "id, user_id, category, started_at, duration_sec, calculated_value";

    @Override
    public break_entry create(break_entry entidade) throws SQLException {
        String sql = "INSERT INTO break_entry (user_id, category, started_at, duration_sec, calculated_value) "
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
    public Optional<break_entry> findById(Integer id) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM break_entry WHERE id = ?";

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<break_entry> listAll() throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM break_entry ORDER BY started_at DESC";
        List<break_entry> entries = new ArrayList<>();

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                entries.add(map(rs));
            }
        }
        return entries;
    }

    /** Todas as pausas de um usuário, da mais recente para a mais antiga. */
    public List<break_entry> listByUser(int userId) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM break_entry WHERE user_id = ? ORDER BY started_at DESC";
        List<break_entry> entries = new ArrayList<>();

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entries.add(map(rs));
                }
            }
        }
        return entries;
    }

    /**
      Pausas de um usuário no intervalo.
      Usa o índice idx_break_user_date (user_id, started_at).
      Ex.: para filtrar um dia, passe from = 00:00 do dia e to = 00:00 do dia seguinte.
     **/
    public List<break_entry> listByUserAndPeriod(int userId, LocalDateTime from, LocalDateTime to)
            throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM break_entry "
                + "WHERE user_id = ? AND started_at >= ? AND started_at < ? "
                + "ORDER BY started_at DESC";
        List<break_entry> entries = new ArrayList<>();

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setTimestamp(2, Timestamp.valueOf(from));
            ps.setTimestamp(3, Timestamp.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entries.add(map(rs));
                }
            }
        }
        return entries;
    }

    @Override
    public boolean update(break_entry entidade) throws SQLException {
        if (entidade.getId() == null) {
            throw new IllegalArgumentException("Não é possível atualizar uma pausa sem id");
        }
        String sql = "UPDATE break_entry SET user_id = ?, category = ?, started_at = ?, "
                + "duration_sec = ?, calculated_value = ? WHERE id = ?";

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            bindFields(ps, entidade);
            ps.setInt(6, entidade.getId());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean delete(Integer id) throws SQLException {
        String sql = "DELETE FROM break_entry WHERE id = ?";

        try (Connection conn = ConnectionFactory.openConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // ---------------------------------------------------------------- helpers

    /** Preenche os parâmetros 1..5 (mesma ordem no INSERT e no UPDATE). */
    private void bindFields(PreparedStatement ps, break_entry entry) throws SQLException {
        ps.setInt(1, entry.getUserId());
        ps.setString(2, entry.getCategory().getLabel());
        ps.setTimestamp(3, Timestamp.valueOf(entry.getStartedAt()));
        ps.setInt(4, entry.getDurationSec());
        ps.setBigDecimal(5, entry.getCalculatedValue());
    }

    private break_entry map(ResultSet rs) throws SQLException {
        return new break_entry(
                rs.getInt("id"),
                rs.getInt("user_id"),
                break_category.fromLabel(rs.getString("category")),
                rs.getTimestamp("started_at").toLocalDateTime(),
                rs.getInt("duration_sec"),
                rs.getBigDecimal("calculated_value"));
    }
}
