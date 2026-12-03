# Como o PeyDey leva uma pausa do Android ao MySQL

Ana recebe R$ 3.520 por mês, trabalha 176 horas mensais e registra um café de seis minutos. O app mostra **R$ 2,00**. Quem chegou a esse valor? O que o botão **Salvar** enviou? Como o histórico recupera a mesma pausa depois que Ana fecha o aplicativo?

Vamos acompanhar essa conta e essa pausa. Os nomes de classes e métodos são os da implementação. Os IDs `7` para Ana e `42` para o café são exemplos. Em uma execução real, o MySQL gera os dois.

## Como ler as camadas

| Onde procurar | Responsabilidade | Pergunta para fazer ao ler |
|---|---|---|
| Android, em [com/example/peydey](../app/src/main/java/com/example/peydey/) | A `Activity` lê o formulário. `UserDao` e `HistoryRepository` montam ou interpretam JSON. `ApiClient` envia a requisição pelo Volley. | Quais dados a tela já conhece e quais precisa pedir ao servidor? |
| Backend, em [api_main.java](../backend/src/main/java/api/api_main.java) | O Javalin escolhe um *handler*, a função associada ao método HTTP e ao caminho da rota. | De onde o handler lê cada dado — corpo, caminho ou parâmetros de consulta? |
| Backend, nos pacotes [dao](../backend/src/main/java/dao/) e [model](../backend/src/main/java/model/) | Os *records* de request representam a entrada. As entidades Java validam dados e calculam valores. Os *records* de response definem os campos devolvidos. | O que o cliente fornece e o que o servidor determina? |
| Backend, em [app_user_Dao.java](../backend/src/main/java/dao/app_user_Dao.java), [break_entry_Dao.java](../backend/src/main/java/dao/break_entry_Dao.java) e [ConnectionFactory.java](../backend/src/main/java/config/ConnectionFactory.java) | As DAOs implementam `CrudDao`. Elas abrem conexões JDBC, executam SQL e transformam linhas em entidades. | Qual tabela é lida ou alterada? Qual ID identifica a linha? |
| MySQL, definido na [migration das tabelas](../db/migrations/001_create_tables.sql) | `app_user` guarda contas. `break_entry.user_id` referencia `app_user.id`. Uma conta pode ter várias pausas. | Quais regras continuam valendo dentro do banco? |

O emulador chama a API em `http://10.0.2.2:7070` por padrão. O processo Java do backend abre a conexão com `jdbc:mysql://127.0.0.1:3306/peydey`. O [Docker Compose](../docker-compose.yaml) sobe o MySQL 8.4 e mantém os dados em um volume. O servidor Javalin roda em um processo separado.

## Criar conta

**Se Ana digitar senhas diferentes nos dois campos, até qual camada o cadastro chega?** A própria tela compara os textos e encerra a tentativa. Ao confirmar a mesma senha, o fluxo segue.

1. `CreateUserActivity` lê nome, e-mail, senha, salário e horas. A confirmação da senha cumpriu sua função na tela. `ApiClient.criarUsuario` usa `UserDao.cadastro` para montar o JSON. Um salário digitado com vírgula é convertido para número.
2. O Volley envia `POST /api/users` com um corpo como este:

   ```json
   {"name":"Ana","email":"ana@example.com","password":"senha-de-exemplo","monthlySalary":3520.00,"monthlyHours":176}
   ```

3. No handler, `lerCorpo(ctx, user_request.class)` chama `ctx.bodyAsClass`. Assim, por exemplo, o número do campo `monthlySalary` fica disponível em `request.monthlySalary()`. O handler exige e-mail e senha, gera um hash BCrypt e constrói um `app_user`. A entidade valida nome, salário maior ou igual a zero e horas maiores que zero. Se Ana omitir salário ou horas, a rota aplica os padrões de R$ 0 e 176 horas, respectivamente.
4. `app_user_Dao.create` abre a conexão, prepara o comando abaixo e preenche cada `?` com o valor correspondente. O hash ocupa o terceiro parâmetro. `executeUpdate()` faz a gravação e `getGeneratedKeys()` recupera o novo ID.

   ```sql
   INSERT INTO app_user (name, email, password_hash, monthly_salary, monthly_hours)
   VALUES (?, ?, ?, ?, ?)
   ```

5. `user_response.from(user)` seleciona os campos públicos. A API responde `201 Created`. O Android converte a resposta em `AppUser`, confirma o cadastro e retorna ao login.

   ```json
   {"id":7,"name":"Ana","email":"ana@example.com","monthlySalary":3520.00,"monthlyHours":176}
   ```

**Onde se decide que dois cadastros não podem usar o mesmo e-mail?** A coluna `app_user.email` tem a restrição `UNIQUE`. Se um segundo cadastro chegar ao banco com o mesmo endereço, a violação de integridade é convertida em HTTP `409`.

## Fazer login

**O login bem-sucedido precisa escrever algo em `app_user`?** A operação no MySQL é uma leitura. A gravação que interessa à próxima tela acontece no Android.

1. `LoginActivity` chama `ApiClient.login`. `UserDao.login` monta o corpo de `POST /api/login` com `{"email":"ana@example.com","password":"senha-de-exemplo"}`.
2. A rota lê um `login_request` e chama `app_user_Dao.findByEmail(email)`. A DAO executa um `SELECT` em `app_user` com `WHERE email = ?`. Se encontra uma linha, `map(ResultSet)` reconstrói um `app_user`, incluindo o hash necessário à verificação.
3. `passwordEncoder.matches(senha, user.getPasswordHash())` verifica a senha. E-mail desconhecido e senha incorreta geram a mesma resposta `401`, com `{"erro":"E-mail ou senha inválidos"}`. No sucesso, a rota devolve `200 OK` com o mesmo formato de `user_response` do cadastro.
4. No callback de sucesso, `SessionManager.createSession` salva o ID, o nome, o e-mail, o salário, as horas e o estado de login em `SharedPreferences`. A tela abre `HomePageActivity`. Esse ID identifica o usuário nas próximas chamadas do app. A implementação atual usa sessão local no Android e as rotas mostradas recebem IDs diretamente, sem emitir ou verificar um token de sessão.

**Para experimentar**, entre com a [conta de exemplo do README](../README.md#4-entrar-com-o-usuário-de-exemplo) ou crie uma conta pelo app. A [migration do usuário de exemplo](../db/migrations/002_demo_user.sql) grava o hash BCrypt usado pelo login.

## Inserir uma pausa pelo modal

**Em que instante os seis minutos de café passam a existir no banco?** Abrir o modal, preencher a duração e ver a estimativa são ações locais. O primeiro pedido de gravação acontece ao tocar em **Salvar**.

```mermaid
sequenceDiagram
    participant A as Android
    participant J as Rota Javalin
    participant U as app_user_Dao
    participant P as break_entry_Dao
    participant B as MySQL
    A->>J: POST /api/breaks com os dados do modal
    J->>J: Ler break_entry_request
    J->>U: findById(7)
    U->>B: SELECT do usuário
    B-->>U: Linha de Ana
    U-->>J: app_user
    J->>J: break_entry.of calcula o valor
    J->>P: create(entry)
    P->>B: INSERT em break_entry
    B-->>P: ID gerado
    P-->>J: Entidade com ID
    J-->>A: 201 com break_entry_response
    A->>J: GET /api/breaks?userId=7 para atualizar os totais
```

**Como três botões usam o mesmo formulário?** Cada botão na tela Início chama `HomePageActivity.showAddBreakEntryModal(categoryName)` com um rótulo diferente. Os rótulos aceitos são `Café`, `Cagada remunerada` e `Conversinha paralela`. O método carrega [dialog_add_break_entry.xml](../app/src/main/res/layout/dialog_add_break_entry.xml) em um `AlertDialog`, lê o usuário da sessão e preenche a data e a hora atuais. No vocabulário do projeto, cada inserção feita por esse modal é um **registro de pausa**.

**De onde vêm os 360 segundos e os R$ 2,00?** Um `TextWatcher` reage à digitação. `durationSeconds` converte minutos e segundos em um inteiro e `updateCalculatedValue` exibe a prévia usando os dados da sessão. Ao salvar, a tela exige duração positiva. `HistoryRepository.novaPausa` monta o corpo que `ApiClient.criarPausa` envia.

```json
{"userId":7,"category":"Café","startedAt":"2026-12-02T09:30:00","durationSec":360}
```

O handler lê um `break_entry_request`, busca Ana por ID, interpreta a data e converte o rótulo em `break_category`. `break_entry.of` chama `app_user.valueForSeconds` usando os dados lidos do MySQL. A conta é `3520 × 360 ÷ (176 × 3600) = 2,00`. O servidor usa `BigDecimal` com duas casas decimais e arredondamento `HALF_UP`. É esse valor que entra no histórico.

**Como um campo JSON vira coluna?** Em `break_entry_Dao.create`, `bindFields` associa `userId` a `user_id`, o rótulo a `category`, `startedAt` a `started_at` como timestamp, `durationSec` a `duration_sec` e o valor calculado a `calculated_value`. O MySQL verifica a chave estrangeira, a categoria e a duração antes de aceitar a linha.

```sql
INSERT INTO break_entry (user_id, category, started_at, duration_sec, calculated_value)
VALUES (?, ?, ?, ?, ?)
```

A DAO recupera a chave gerada. `break_entry_response.from` devolve o rótulo da categoria e a data em formato ISO. O Volley recebe `201`, `HistoryRepository.converterPausa` cria o objeto Android `BreakEntry` e o callback chama `refreshTotals()`.

```json
{"id":42,"userId":7,"category":"Café","startedAt":"2026-12-02T09:30:00","durationSec":360,"calculatedValue":2.00}
```

## Ler o histórico e entender os totais

**Ana tem nove pausas. Por que a primeira página mostra quatro?** A API entrega a lista do usuário. A divisão em páginas acontece depois, dentro do Android.

1. Ao abrir ou retomar o Histórico, `HistoryActivity.onResume()` chama `reload()`. O ID da sessão vai no endereço de `GET /api/breaks?userId=7`. O handler lê `ctx.queryParam("userId")`. Essa consulta dispensa um DTO de corpo.
2. `break_entry_Dao.listByUser(7)` executa a consulta abaixo. `map(ResultSet)` converte cada linha em `break_entry`. A rota aplica `break_entry_response.from` a cada entidade e devolve `200` com um array JSON. Para um usuário sem pausas, o array é `[]`.

   ```sql
   SELECT id, user_id, category, started_at, duration_sec, calculated_value
   FROM break_entry WHERE user_id = ? ORDER BY started_at DESC
   ```

3. `ApiClient.listarPausas` usa `JsonArrayRequest`. `HistoryRepository.converterLista` transforma o array em `List<BreakEntry>`. `loadPageData()` seleciona até quatro itens com `subList`, e `HistoryAdapter` os exibe no `RecyclerView`. Com nove pausas, as páginas têm quatro, quatro e uma. **Próxima** troca o trecho exibido usando a lista já recebida.

**O que significa “geral” neste projeto?** Há três leituras que vale distinguir.

| Onde | Quais registros entram | O que o usuário vê |
|---|---|---|
| Início | `refreshTotals()` busca as pausas da conta e compara o começo de `startedAt` com a data local de hoje | Quantidade e valor por categoria hoje, além do ganho do dia |
| Perfil | `ProfileActivity` percorre todas as pausas da conta | Contagens por categoria, soma de segundos e de valores. Cada registro de café acrescenta 110 mg à estimativa de cafeína |
| API geral | `GET /api/breaks` sem parâmetros chama `break_entry_Dao.listAll()` | A resposta reúne as pausas de todas as contas. A aba Histórico do app chama a variante com `userId` |

A API também aceita `GET /api/breaks/42` para consultar uma pausa por ID e um intervalo como `GET /api/breaks?userId=7&from=2026-12-02&to=2026-12-03`. Neste último caso, `listByUserAndPeriod` inclui o início do dia 2 e usa o início do dia 3 como limite exclusivo. O índice `idx_break_user_date` reúne justamente as colunas `user_id` e `started_at`.

## Editar uma pausa no Histórico

**Ana corrige a duração de seis para nove minutos. Como o servidor sabe qual pausa editar e o que mudou?** O ID da pausa vai no caminho. Os campos alterados vão no corpo.

1. O lápis na linha aciona `HistoryAdapter.OnRecordActionListener.onEdit`. `HistoryActivity.showRecordFormDialog` carrega [dialog_record_form.xml](../app/src/main/res/layout/dialog_record_form.xml) com a categoria, o início e a duração atuais. Neste formulário, a duração é digitada diretamente em **segundos**.
2. Ao salvar, `HistoryRepository.alteracoes` compara os valores com o `BreakEntry` original. Para essa correção, `ApiClient.atualizarPausa` envia `PUT /api/breaks/42` com `{"durationSec":540}`.
3. A rota lê `42` por `lerId(ctx)`, interpreta o corpo como `break_entry_request` e chama `break_entry_Dao.findById(42)`. Aplica à entidade carregada os campos presentes. Como recebeu `durationSec`, consulta o dono da pausa e recalcula o valor. Com o mesmo salário e carga horária, o resultado passa a **R$ 3,00**. Uma edição apenas da categoria ou da data preserva o valor já registrado.
4. A DAO recebe a entidade completa e preenche o SQL abaixo. O último parâmetro identifica a linha. A resposta `200` contém a pausa atualizada. No callback, o app chama `reload()` para mostrar o estado persistido.

   ```sql
   UPDATE break_entry
   SET user_id = ?, category = ?, started_at = ?, duration_sec = ?, calculated_value = ?
   WHERE id = ?
   ```

**Por que um JSON com um só campo pode gerar um UPDATE com cinco colunas?** O handler primeiro reconstrói a entidade a partir da linha existente. Assim, os campos omitidos conservam os valores lidos do banco. A DAO recebe todos os valores necessários para o comando.

## Excluir uma pausa no Histórico

**Como o app confirma uma exclusão se o servidor devolve uma resposta vazia?**

1. O ícone da lixeira aciona `onDelete(record)`. A tela abre uma confirmação. Só ao tocar em **Excluir** ela chama `ApiClient.excluirPausa(record.getId(), ...)`.
2. O Volley envia `DELETE /api/breaks/42`. O handler extrai o ID do caminho e chama `break_entry_Dao.delete(42)`. A DAO executa `DELETE FROM break_entry WHERE id = ?` e verifica quantas linhas foram afetadas.
3. Uma linha removida resulta em `204 No Content`. O cliente usa `StringRequest`, aceita o corpo vazio e dispara `reload()`. Se a pausa já tiver sido excluída, a DAO retorna `false` e a rota responde `404`. Se a última página ficar vazia após uma exclusão bem-sucedida, `loadPageData()` ajusta a página atual.

## Laboratório de leitura

Use uma conta de estudo recém-criada com salário de R$ 3.520 e 176 horas mensais. Execute as ações pelo app e acompanhe o banco com uma consulta **somente de leitura**. Para abrir o cliente MySQL no ambiente do projeto, use `docker compose exec db mysql -u root -p peydey` e informe a senha configurada no Compose. Substitua o e-mail na consulta pelo da conta usada.

```sql
SELECT u.id AS conta, b.id AS pausa, b.category, b.started_at,
       b.duration_sec, b.calculated_value
FROM app_user AS u
LEFT JOIN break_entry AS b ON b.user_id = u.id
WHERE u.email = 'ana@example.com'
ORDER BY b.started_at DESC;
```

| Faça pelo app | Antes de consultar, tente prever | Resultado esperado |
|---|---|---|
| Crie a conta e faça login | Quantas linhas de usuário o login acrescentou? | Uma conta cadastrada no total. O login acrescentou zero. O `LEFT JOIN` mostra a conta com os campos da pausa nulos |
| Abra o modal de café, digite seis minutos e cancele | A prévia de R$ 2,00 gerou uma linha? | A consulta continua exibindo a conta sem pausa |
| Abra novamente e salve os seis minutos com a data de hoje | Qual ID é gerado agora? | Uma pausa com ID próprio, 360 segundos e R$ 2,00. O perfil mostra 110 mg de cafeína |
| Edite para 540 segundos | Quais valores devem mudar? | O ID continua o mesmo. A duração passa a 540 e o valor a R$ 3,00. A cafeína continua em 110 mg porque ainda há um único café |
| Confirme a exclusão e reabra o perfil | O que resta no histórico e na consulta? | Histórico vazio, cafeína em 0 mg e conta preservada. O `LEFT JOIN` volta a mostrar campos nulos para a pausa |

Para observar esse percurso no depurador, coloque um ponto de parada em `showAddBreakEntryModal` no Android e outros no handler de `POST /api/breaks` e em `break_entry_Dao.create` no backend. Compare o JSON antes do envio, a entidade antes de `executeUpdate()` e o ID após `getGeneratedKeys()`. Depois acompanhe o callback que solicita a lista atualizada.

**Se a tela mostrar um erro, que evidência indica até onde a operação chegou?** Uma duração inválida detectada no modal interrompe o envio. Uma resposta HTTP com `{"erro":"..."}` indica que a requisição chegou à API. Em `api_main.executar`, validações viram `400`, credenciais inválidas viram `401`, registros ausentes viram `404`, conflitos de integridade viram `409` e falhas internas ou de banco viram `500`. No Android, `ApiClient.mensagemErro` lê esse JSON. Uma falha de conexão deixa o Volley sem resposta HTTP para interpretar.
