package api;

import dao.app_user_Dao;
import dao.break_entry_Dao;
import dao.break_entry_request;
import dao.break_entry_response;
import dao.login_request;
import dao.user_request;
import dao.user_response;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpResponseException;
import model.app_user;
import model.break_category;
import model.break_entry;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

public class api_main {

    private static final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public static void main(String[] args) {

        app_user_Dao userDao = new app_user_Dao();
        break_entry_Dao breakDao = new break_entry_Dao();

        int porta = Integer.parseInt(
                System.getenv().getOrDefault("API_PORT", "7070")
        );

        Javalin app = Javalin.create(config -> {

            // Rota inicial
            config.routes.get("/", ctx ->
                    ctx.json(Map.of(
                            "aplicacao", "PeyDey",
                            "status", "online"
                    ))
            );

            // ================================================================
            // USUÁRIOS
            // ================================================================

            // Listar todos os usuários
            config.routes.get("/api/users", ctx ->
                    executar(ctx, () ->
                            ctx.json(
                                    userDao.listAll().stream()
                                            .map(user_response::from)
                                            .toList()
                            )
                    )
            );

            // Buscar usuário por ID
            config.routes.get("/api/users/{id}", ctx ->
                    executar(ctx, () -> {

                        int id = lerId(ctx);

                        app_user user = userDao.findById(id).orElseThrow(
                                () -> new NoSuchElementException("Usuário não encontrado!")
                        );

                        ctx.json(user_response.from(user));
                    })
            );

            // Criar usuário
            config.routes.post("/api/users", ctx ->
                    executar(ctx, () -> {

                        user_request request = lerCorpo(ctx, user_request.class);

                        app_user user = new app_user(
                                request.name(),
                                obrigatorio(request.email(), "E-mail"),
                                passwordEncoder.encode(obrigatorio(request.password(), "Senha")),
                                request.monthlySalary() == null ? BigDecimal.ZERO : request.monthlySalary(),
                                request.monthlyHours() == null ? app_user.DEFAULT_MONTHLY_HOURS : request.monthlyHours()
                        );

                        ctx.status(201).json(
                                user_response.from(userDao.create(user))
                        );
                    })
            );

            // Atualizar usuário (campo ausente no JSON mantém o valor atual)
            config.routes.put("/api/users/{id}", ctx ->
                    executar(ctx, () -> {

                        int id = lerId(ctx);
                        user_request request = lerCorpo(ctx, user_request.class);

                        app_user user = userDao.findById(id).orElseThrow(
                                () -> new NoSuchElementException("Usuário não encontrado!")
                        );

                        if (request.name() != null) {
                            user.setName(request.name());
                        }
                        if (request.email() != null) {
                            user.setEmail(obrigatorio(request.email(), "E-mail"));
                        }
                        if (request.password() != null) {
                            user.setPasswordHash(
                                    passwordEncoder.encode(obrigatorio(request.password(), "Senha"))
                            );
                        }
                        if (request.monthlySalary() != null) {
                            user.setMonthlySalary(request.monthlySalary());
                        }
                        if (request.monthlyHours() != null) {
                            user.setMonthlyHours(request.monthlyHours());
                        }

                        if (!userDao.update(user)) {
                            throw new NoSuchElementException("Usuário não encontrado!");
                        }

                        ctx.json(user_response.from(user));
                    })
            );

            // Excluir usuário (as pausas dele somem junto: ON DELETE CASCADE)
            config.routes.delete("/api/users/{id}", ctx ->
                    executar(ctx, () -> {

                        int id = lerId(ctx);

                        if (!userDao.delete(id)) {
                            throw new NoSuchElementException("Usuário não encontrado!");
                        }

                        ctx.status(204);
                    })
            );

            // Login (compara a senha com o hash salvo)
            config.routes.post("/api/login", ctx ->
                    executar(ctx, () -> {

                        login_request request = lerCorpo(ctx, login_request.class);

                        String email = obrigatorio(request.email(), "E-mail");
                        String senha = obrigatorio(request.password(), "Senha");

                        // Mesma mensagem para "e-mail não existe" e "senha errada",
                        // assim ninguém descobre quais e-mails estão cadastrados.
                        app_user user = userDao.findByEmail(email).orElseThrow(
                                () -> new SecurityException("E-mail ou senha inválidos")
                        );

                        if (!passwordEncoder.matches(senha, user.getPasswordHash())) {
                            throw new SecurityException("E-mail ou senha inválidos");
                        }

                        ctx.json(user_response.from(user));
                    })
            );

            /*  PAUSAS

             Listar pausas
               /api/breaks                                    -> todas
               /api/breaks?userId=1                           -> do usuário
               /api/breaks?userId=1&from=2026-11-28&to=2026-11-29
                                                              -> do usuário no intervalo [from, to)*/
            config.routes.get("/api/breaks", ctx ->
                    executar(ctx, () -> {

                        String userIdParam = ctx.queryParam("userId");
                        String from = ctx.queryParam("from");
                        String to = ctx.queryParam("to");

                        List<break_entry> entries;

                        if (userIdParam == null) {
                            if (from != null || to != null) {
                                throw new IllegalArgumentException("Os filtros from/to exigem userId");
                            }
                            entries = breakDao.listAll();

                        } else {
                            int userId = lerInteiro(userIdParam, "userId");

                            if (from == null && to == null) {
                                entries = breakDao.listByUser(userId);
                            } else {
                                entries = breakDao.listByUserAndPeriod(
                                        userId,
                                        lerDataHora(obrigatorio(from, "from"), "from"),
                                        lerDataHora(obrigatorio(to, "to"), "to")
                                );
                            }
                        }

                        ctx.json(
                                entries.stream()
                                        .map(break_entry_response::from)
                                        .toList()
                        );
                    })
            );

            // Buscar pausa por ID
            config.routes.get("/api/breaks/{id}", ctx ->
                    executar(ctx, () -> {

                        int id = lerId(ctx);

                        break_entry entry = breakDao.findById(id).orElseThrow(
                                () -> new NoSuchElementException("Pausa não encontrada!")
                        );

                        ctx.json(break_entry_response.from(entry));
                    })
            );

            // Criar pausa (o valor é calculado aqui, a partir do salário do usuário)
            config.routes.post("/api/breaks", ctx ->
                    executar(ctx, () -> {

                        break_entry_request request = lerCorpo(ctx, break_entry_request.class);

                        if (request.userId() == null) {
                            throw new IllegalArgumentException("userId é obrigatório");
                        }
                        if (request.durationSec() == null) {
                            throw new IllegalArgumentException("durationSec é obrigatório");
                        }

                        app_user user = userDao.findById(request.userId()).orElseThrow(
                                () -> new NoSuchElementException("Usuário não encontrado!")
                        );

                        LocalDateTime inicio = request.startedAt() == null
                                ? LocalDateTime.now().withNano(0)
                                : lerDataHora(request.startedAt(), "startedAt");

                        break_entry entry = break_entry.of(
                                user,
                                break_category.fromLabel(obrigatorio(request.category(), "category")),
                                inicio,
                                request.durationSec()
                        );

                        ctx.status(201).json(
                                break_entry_response.from(breakDao.create(entry))
                        );
                    })
            );

            // Atualizar pausa (campo ausente mantém o valor atual; userId do corpo é ignorado)
            config.routes.put("/api/breaks/{id}", ctx ->
                    executar(ctx, () -> {

                        int id = lerId(ctx);
                        break_entry_request request = lerCorpo(ctx, break_entry_request.class);

                        break_entry entry = breakDao.findById(id).orElseThrow(
                                () -> new NoSuchElementException("Pausa não encontrada!")
                        );

                        if (request.category() != null) {
                            entry.setCategory(break_category.fromLabel(request.category()));
                        }
                        if (request.startedAt() != null) {
                            entry.setStartedAt(lerDataHora(request.startedAt(), "startedAt"));
                        }
                        if (request.durationSec() != null) {
                            entry.setDurationSec(request.durationSec());

                            // Só recalcula o valor se a duração mudou; trocar a categoria
                            // ou a data não deve "reprecificar" uma pausa antiga.
                            app_user user = userDao.findById(entry.getUserId()).orElseThrow(
                                    () -> new NoSuchElementException("Usuário não encontrado!")
                            );
                            entry.setCalculatedValue(user.valueForSeconds(entry.getDurationSec()));
                        }

                        if (!breakDao.update(entry)) {
                            throw new NoSuchElementException("Pausa não encontrada!");
                        }

                        ctx.json(break_entry_response.from(entry));
                    })
            );

            // Excluir pausa
            config.routes.delete("/api/breaks/{id}", ctx ->
                    executar(ctx, () -> {

                        int id = lerId(ctx);

                        if (!breakDao.delete(id)) {
                            throw new NoSuchElementException("Pausa não encontrada!");
                        }

                        ctx.status(204);
                    })
            );

        }).start(porta);

        System.out.println(
                "API iniciada na porta " + porta
        );
    }

    // Funções auxiliares de leitura/validação (erros viram HTTP 400)

    private static int lerId(Context ctx) {
        return lerInteiro(ctx.pathParam("id"), "id");
    }

    private static int lerInteiro(String valor, String campo) {
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(campo + " deve ser um número inteiro");
        }
    }

    private static <T> T lerCorpo(Context ctx, Class<T> tipo) {
        T corpo;
        try {
            corpo = ctx.bodyAsClass(tipo);
        } catch (HttpResponseException e) {
            throw e;
        } catch (Exception e) {
            // O Javalin deixa passar a exceção checada do Json (JsonProcessingException)
            // sem declará-la, por isso o catch é Exception e não só RuntimeException.
            throw new IllegalArgumentException(
                    "Corpo da requisição inválido (JSON malformado, campo desconhecido ou tipo errado)"
            );
        }
        if (corpo == null) {
            throw new IllegalArgumentException("Corpo da requisição é obrigatório");
        }
        return corpo;
    }

    private static String obrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " é obrigatório");
        }
        return valor.trim();
    }

    // Aceita "2026-11-28" (vira 00:00) ou "2026-11-28T09:30:00". Descarta frações de segundo.
    private static LocalDateTime lerDataHora(String valor, String campo) {
        try {
            String texto = valor.trim();
            LocalDateTime data = texto.length() == 10
                    ? LocalDate.parse(texto).atStartOfDay()
                    : LocalDateTime.parse(texto);
            return data.withNano(0);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    campo + " inválido. Use 2026-11-28 ou 2026-11-28T09:30:00"
            );
        }
    }

    // Tratamento centralizado de exceções

    private static void executar(Context ctx, AcaoHTTP acao) {

        try {

            acao.executar();

        } catch (HttpResponseException e) {

            // Erros do próprio Javalin (ex.: Content-Type inválido) no mesmo formato {"erro": ...}
            ctx.status(e.getStatus()).json(
                    Map.of("erro", e.getMessage())
            );

        } catch (NoSuchElementException e) {

            ctx.status(404).json(
                    Map.of("erro", e.getMessage())
            );

        } catch (IllegalArgumentException e) {

            ctx.status(400).json(
                    Map.of("erro", e.getMessage())
            );

        } catch (SecurityException e) {

            ctx.status(401).json(
                    Map.of("erro", e.getMessage())
            );

        } catch (SQLIntegrityConstraintViolationException e) {

            // E-mail repetido, pausa com usuário inexistente, CHECK de ruim.
            ctx.status(409).json(
                    Map.of("erro", "Conflito: e-mail já cadastrado ou dados violam uma regra do banco")
            );

        } catch (SQLException e) {

            e.printStackTrace();

            ctx.status(500).json(
                    Map.of("erro", "Falha ao acessar banco de dados!")
            );

        } catch (Exception e) {

            e.printStackTrace();

            ctx.status(500).json(
                    Map.of("erro", "Erro interno na API")
            );
        }
    }

    @FunctionalInterface
    private interface AcaoHTTP {

        void executar() throws Exception;

    }
}
