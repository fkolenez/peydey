# PeiDay

**Aplicativo Android de Controle e Estatísticas de Pausas no Expediente**

![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![POO II](https://img.shields.io/badge/Disciplina-POO%20II-2E7D32?style=for-the-badge)

## Como executar o projeto

O Android roda no emulador, a API Java roda no computador e o Docker Compose sobe o MySQL e aplica as migrations. Execute os comandos abaixo na raiz do repositório. Você precisa do Git, Docker com Compose v2.20 ou superior, JDK 21 ou superior e Maven 3.9 para a API. Para o app, use o Android Studio com o SDK 37, JDK 25 para o Gradle e um emulador Android.

### 1. Preparar o ambiente

```bash
git clone https://github.com/fkolenez/peydey.git
cd peydey
cp .env.example .env
```

No Windows, você também pode duplicar `.env.example` como `.env` pelo Explorer. Se já tem um clone, comece na pasta dele. Edite o `.env` para configurar seu ambiente. Em um banco já existente, mantenha a senha que foi usada na criação do volume. [Modelo de configuração](.env.example)

| Variável | Para que serve | Padrão local |
| --- | --- | --- |
| `MYSQL_ROOT_PASSWORD` | Senha do MySQL usada pelo Compose e pelo serviço de migrations | `root` |
| `MYSQL_PORT` | Porta em que o computador acessa o banco | `3306` |
| `DB_URL` | Endereço JDBC usado pela API | `jdbc:mysql://127.0.0.1:3306/peydey`, acompanha `MYSQL_PORT` |
| `DB_USER` e `DB_PASSWORD` | Credenciais que a API usa para acessar o MySQL | `root` e o valor de `MYSQL_ROOT_PASSWORD` |
| `API_PORT` | Porta HTTP em que a API atende o Android | `7070` |

### 2. Subir o banco e aplicar as migrations

Com o Docker em execução, rode:

```bash
docker compose up -d
docker compose logs migrate
docker compose ps -a
```

Na primeira execução, o serviço `migrate` aguarda o MySQL ficar pronto, cria as tabelas `app_user` e `break_entry` e insere o usuário de exemplo. Ao ver **Migrations concluídas**, pode iniciar a API. O serviço `migrate` termina com código 0 e o serviço `db` continua em execução. [Criação das tabelas](db/migrations/001_create_tables.sql) · [Criação do usuário de exemplo](db/migrations/002_demo_user.sql)

O histórico fica em `schema_migrations`. Em volumes criados por versões anteriores do PeyDey, o mesmo comando reconhece as tabelas existentes e acrescenta a conta de exemplo. Para parar o ambiente e manter os dados no volume, use `docker compose down`.

### 3. Iniciar a API

No macOS ou Linux, exporte as variáveis do `.env` no terminal que executará o Maven. O Compose lê o arquivo automaticamente. O processo Java recebe os valores pelo ambiente do terminal.

```bash
set -a
. ./.env
set +a
mvn -f backend/pom.xml compile spring-boot:run
```

Deixe esse terminal aberto. No navegador do computador, abra `http://127.0.0.1:7070/`. Com a API pronta, o JSON contém `"status":"online"`. Se alterou `API_PORT`, use a porta escolhida.

Pelo IntelliJ, inclusive no Windows, abra `backend/pom.xml` como projeto Maven, configure `DB_URL`, `DB_USER`, `DB_PASSWORD` e `API_PORT` em **Run → Edit Configurations → Environment variables** com os valores finais do seu ambiente, e execute o método `main`. [Ponto de entrada da API](backend/src/main/java/api/api_main.java)

### 4. Entrar com o usuário de exemplo

Abra a raiz do projeto no Android Studio, aguarde a sincronização do Gradle, selecione o módulo **app** e um emulador e clique em **Run** na variante `debug`. Na tela de login, entre com a conta criada pela migration:

| Campo no app | Valor |
| --- | --- |
| E-mail | `demo@peydey.test` |
| Senha | `PeyDey123!` |

A conta tem salário mensal de **R$ 3.520,00** e carga de **176 horas**. Para conferir a integração, registre uma pausa de **Café** com **6 minutos**. Ao aparecer **Pausa registrada**, abra o **Histórico**. A pausa deve aparecer com valor de **R$ 2,00**.

### Se o app mostrar “Falha de conexão com a API”

- No computador, confirme que `http://127.0.0.1:7070/` responde. Se o login der erro de banco, confira `docker compose ps -a`, `docker compose logs migrate` e as credenciais usadas pela API.
- No navegador do emulador, abra `http://10.0.2.2:7070/`. Esse é o endereço padrão para chegar à API do computador. Se o Android solicitar acesso à rede local, autorize.
- Em um celular físico na mesma rede Wi-Fi, use o IP do computador. Configure, por exemplo, `peydeyApiUrl=http://192.168.1.10:7070` no arquivo `~/.gradle/gradle.properties` e reinstale o app de debug. Se mudou a porta da API, ajuste essa propriedade também para o emulador. [Configuração do app](app/build.gradle)

## Sobre o Projeto

[Guia de estudo do fluxo completo, das telas Android às rotas Javalin e ao MySQL](docs/FLUXO_DO_SISTEMA.md)

O PeiDay é um aplicativo Android desenvolvido em Java para a disciplina de **Programação Orientada a Objetos II**. Ele registra o tempo gasto em pausas durante o expediente, como café, conversa, caminhada ou almoço, e converte esse tempo em valor financeiro estimado a partir do salário informado pelo usuário.

A partir dos registros, o sistema gera estatísticas como o tempo total em pausas, o dinheiro acumulado, a categoria mais frequente e a maior pausa registrada, além de um sistema de conquistas que adiciona gamificação ao uso. Uma pausa de café de cerca de 13 minutos para quem ganha R$ 34,50 por hora, por exemplo, resulta em aproximadamente R$ 7,36.

O objetivo acadêmico é aplicar os conceitos de orientação a objetos em um sistema completo, com interface mobile, persistência de dados, validações e relatórios, mantendo o escopo enxuto para ser funcional e fácil de demonstrar.

## Principais Funcionalidades

- Cadastro de perfil com salário mensal e carga horária (ou valor por hora direto)
- Cálculo automático do valor da hora, do minuto e do segundo de trabalho
- Categorias de pausa padrão e personalizadas, com ativação e desativação
- Registro de pausas com categoria, data, duração e valor estimado
- Histórico de registros com filtros por categoria e por data
- Exclusão de registros individuais
- Dashboard com totais, médias e maiores marcas
- Sistema de conquistas desbloqueáveis
- Validação de entradas (salário, carga horária, datas e nomes)
- Persistência de usuários e pausas no MySQL
- Tema claro e escuro

## Tecnologias Utilizadas

### Aplicação

![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)

- **Java** como linguagem principal
- **Android SDK** com layouts em **XML** para a interface
- **Gradle** para build e gerenciamento de dependências, com catálogo de versões
- Fontes personalizadas **Baloo 2** e **Inter**
- Testes unitários locais e testes instrumentados
- Organização em **MVC** (camadas simples)

### Persistência

- O Android envia requisições HTTP à API Java/Javalin. O backend usa JDBC para gravar e consultar os dados no MySQL 8.4.

## Estrutura do Projeto

```text
PeyDey/
├── backend/
│   ├── pom.xml                            # Build Maven do servidor
│   └── src/main/java/
│       ├── api/api_main.java              # Ponto de entrada e rotas HTTP
│       ├── config/ConnectionFactory.java  # Conexão com o MySQL
│       ├── dao/                           # Consultas e gravações SQL
│       └── model/                         # Usuários, categorias e pausas
├── .env.example                           # Modelo de configuração local
├── docker-compose.yaml                    # Serviços db e migrate
├── db/migrations/                         # Scripts SQL aplicados em ordem
├── docs/PROJECT_STANDARDS.md              # Padrões de código
├── build.gradle                           # Configuração de build da raiz
├── settings.gradle                        # Configurações do Gradle e inclusão do módulo :app
├── gradle.properties                      # Propriedades do Gradle
├── gradlew / gradlew.bat                  # Scripts do Gradle Wrapper
├── gradle/
│   ├── libs.versions.toml                 # Catálogo de versões de dependências
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
└── app/                                   # Módulo principal da aplicação Android
    ├── build.gradle                       # Configurações de build do aplicativo (dependencies, SDK, etc.)
    └── src/
        ├── main/                          # Código de produção e recursos do app
        │   ├── AndroidManifest.xml        # Manifesto com declarações de Activities e permissões
        │   ├── java/
        │   │   └── com/example/peydey/    # Pacote Java dos códigos da aplicação
        │   │       ├── MainActivity.java      # Activity principal
        │   │       └── HomePageActivity.java  # Activity da página inicial
        │   └── res/                       # Recursos do projeto
        │       ├── drawable/              # Backgrounds e Ícones
        │       │   ├── bg_add_button.xml
        │       │   ├── bg_category_icon_chat.xml
        │       │   ├── bg_category_icon_coffe.xml
        │       │   ├── bg_category_icon_roll.xml
        │       │   ├── bg_rounded_green.xml
        │       │   ├── category_card.xml
        │       │   ├── ic_add.xml
        │       │   ├── ic_chat.xml
        │       │   ├── ic_coffee.xml
        │       │   ├── ic_launcher_background.xml
        │       │   ├── ic_launcher_foreground.xml
        │       │   ├── ic_person.xml
        │       │   └── ic_roll.xml
        │       ├── font/                  # Fontes personalizadas
        │       │   ├── baloo2.xml
        │       │   └── inter.xml
        │       ├── layout/                # Layouts XML das telas
        │       │   ├── activity_home_page.xml
        │       │   └── activity_main.xml
        │       ├── values/                # Valores Globais (Cores, Temas, Strings)
        │       │   ├── colors.xml
        │       │   ├── font_certs.xml
        │       │   ├── preloaded_fonts.xml
        │       │   ├── strings.xml
        │       │   └── themes.xml
        │       ├── values-night/          # Tema escuro
        │       │   └── themes.xml
        │       └── xml/                   # Regras de backup e dados
        │           ├── backup_rules.xml
        │           └── data_extraction_rules.xml
        ├── test/                          # Testes unitários locais
        │   └── java/com/example/peydey/
        │       └── ExampleUnitTest.java
        └── androidTest/                   # Testes de instrumentação/UI
            └── java/com/example/peydey/
                └── ExampleInstrumentedTest.java
```

## Telas

O aplicativo tem navegação inferior entre Início, Histórico, Ranking e Conquistas, e o Perfil é acessado pelo ícone no topo da tela.

| Tela | Descrição |
| --- | --- |
| Login | Acesso com usuário e senha |
| Início | Ganho acumulado no dia, calculatedo a partir do valor por hora, e lista de categorias com botão para registrar uma pausa |
| Histórico | Registros agrupados por dia, com quantidade, dinheiro ganho e tempo gasto por categoria |
| Ranking | Comparativo entre usuários por categoria, em formato de pódio |
| Conquistas | Conquistas organizadas por categoria, com progresso e níveis |
| Perfil | Dados do usuário, conquistas em destaque e totais gerais |

## Categorias Padrão

| Categoria | Categoria | Categoria |
| --- | --- | --- |
| Café | Banheiro | Conversa |
| Caminhada | Celular | Descanso |
| Almoço | | |

O usuário também pode criar categorias personalizadas. Categorias inativas deixam de aparecer para novos registros, mas continuam no histórico.

## Conquistas

| Conquista | Critério |
| --- | --- |
| Primeiro Café | Registrar uma pausa de café |
| Primeiros R$ 10 | Acumular R$ 10 em pausas |
| Maratonista do Descanso | Registrar uma pausa acima de 30 minutos |
| Semana Consistente | Registrar pausas em 5 dias diferentes |

## Conceitos de POO Aplicados

| Conceito | Aplicação no PeiDay |
| --- | --- |
| Encapsulamento | Atributos privados com acesso por métodos controlados |
| Composição | `Usuario` possui registros; `RegistroPausa` possui `Categoria` |
| Herança | Conquistas específicas herdam de uma classe base `Conquista` |
| Polimorfismo | Cada conquista implementa seu próprio critério de verificação |
| Interface | Repositórios diferentes seguem o mesmo contrato |
| Tratamento de exceções | Validação de salário, carga horária e datas |
| Coleções | Listas de registros, categorias e conquistas |
| Persistência | Histórico salvo na tabela `break_entry` do MySQL |

## Escopo

O projeto reúne a interface Android, a API de cadastro e login, os cálculos de remuneração e a persistência de usuários e pausas no MySQL. A execução descrita acima usa o servidor e o banco locais.

## Roadmap

- [x] Definição do escopo e da modelagem
- [x] Protótipo das telas
- [x] Classes de domínio e cálculos de remuneração
- [x] Persistência de usuários e pausas no MySQL
- [ ] Telas Android (login, início, histórico, ranking, conquistas e perfil)
- [ ] Dashboard e conquistas
- [ ] Apresentação final

## Melhorias Futuras

- Ranking entre colegas
- Exportação de dados para CSV
- Estatísticas mensais
- Conquistas personalizadas
- Versão web

## Desenvolvedor

**Flavio Kolenez**

[![GitHub](https://img.shields.io/badge/GitHub-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/SEU_USUARIO)
[![LinkedIn](https://img.shields.io/badge/LinkedIn-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white)](https://www.linkedin.com/in/SEU_PERFIL)
