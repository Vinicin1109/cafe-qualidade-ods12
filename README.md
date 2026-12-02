# ☕ Qualidade do Café do DF – Relatório Estatístico de Dados Abertos (MPV)

Trabalho de Extensão – 4º semestre · Fatec São Bernardo do Campo – Adib Moisés Dib

MPV (Mínimo Produto Viável) de um **relatório estatístico de dados abertos** sobre meio ambiente e gestão da qualidade.
O projeto analisa a qualidade dos grãos de café de **17 produtores do Distrito Federal** (51 amostras) e aponta
falhas e melhorias com base no **ODS 12 – Consumo e Produção Responsáveis**.

🔗 **Versão pública (GitHub Pages):** `https://SEU-USUARIO.github.io/NOME-DO-REPOSITORIO/` *(trocar depois de publicar)*

---

## O que tem neste repositório

| Pasta | Conteúdo | Disciplina |
|---|---|---|
| `database/` | Scripts SQL documentados: criação e carga do banco, consultas estatísticas e diagnóstico de qualidade (views) | Administração de Banco de Dados |
| `app-web/` | **Aplicação Web** em Java (servidor HTTP do JDK + JDBC/MySQL): CRUD, estatística, regressão e diagnóstico, com gráficos | Linguagem de Programação II |
| `docs/` | **Versão pública** do mesmo site, com os dados exportados do banco (publicada pelo GitHub Pages) | Linguagem de Programação II |
| `app-desktop/` | Aplicação desktop Java Swing (CRUD + tela de Estatísticas) | Linguagem de Programação II |
| `planilha/` | **Planilha inteligente** (Excel): diagnóstico automático, Pareto, Matriz GUT, 5W2H, registro da comunidade e painel | Estatística · Gestão da Qualidade |
| `relatorios/` | Artigo científico (ODS 2) e o Relatório Diagnóstico de Qualidade (ODS 12) | Estatística · Gestão da Qualidade |

## Fonte dos dados

CELESTINO, S. M. C. *Dados edafoclimáticos do DF e qualidade de café*. Embrapa Café, 2026. Redape.
DOI: [10.48432/T4KNVL](https://doi.org/10.48432/T4KNVL) · Licença CC BY-NC 4.0 (uso não comercial, com citação).

Variáveis: teor de água (g/100 g), sólidos solúveis (°Brix), cloreto (%), cafeína e ácido clorogênico (% base seca)
e percentual de grãos retidos nas peneiras 16, 17, 18 e 19.

## Indicadores de qualidade (ODS 12)

| Código | Indicador | Falha quando |
|---|---|---|
| F1 | Umidade (média do teor de água) | > 12,5 g/100 g |
| F2 | Grãos graúdos (P17 + P18 + P19) | < 50% |
| F3 | Sólidos solúveis | < média − 1 desvio padrão (27,9 °Brix) |
| F4 | Uniformidade do lote (máx − mín da P16 entre repetições) | > 10 p.p. |
| F5 | **Aproveitamento dos grãos (P16 a P19)** | < 80% |

Situação do produtor: 0 falhas = **Conforme** · 1 = **Atenção** · 2 ou mais = **Crítico**.
Os limites são premissas do grupo (exceto a umidade) e podem ser alterados na planilha, no site e na tabela `parametros_qualidade`.

**Resultado atual:** 7 produtores conformes, 6 em atenção e 4 críticos · aproveitamento médio de 87,4% · falha mais frequente: poucos grãos graúdos (8 produtores).

---

## Como executar

### 1. Banco de dados (MySQL 8 ou XAMPP)
No MySQL Workbench, abra e execute (raio ⚡), nesta ordem:
1. `database/01_criar_banco.sql` – cria o banco `qualidade_cafe` e insere as 51 amostras
2. `database/02_consultas_estatisticas.sql` – média, mediana, moda, variância, desvio padrão, frequência e regressão em SQL
3. `database/03_diagnostico_qualidade.sql` – parâmetros de qualidade e as views `vw_produtor` e `vw_diagnostico`

### 2. Aplicação Web (com conexão ao MySQL)
1. Copie o driver `mysql-connector-j-X.X.X.jar` para `app-web/lib/`.
2. Em `app-web/config.properties`, coloque a senha do seu MySQL em `db.senha=`.
3. **Windows:** dê dois cliques em `app-web/executar.bat` · **NetBeans:** veja abaixo.
4. Abra no navegador: **http://localhost:8080**

No NetBeans: *File → New Project → Java with Ant → Java Project with Existing Sources* → pasta do projeto = `app-web`,
pasta de código = `app-web/src` → em *Libraries* adicione o `.jar` do driver → clique com o botão direito em
`web/Servidor.java` → *Run File*. O site abre em http://localhost:8080.

Rotas da API: `GET /api/status` · `GET|POST /api/amostras` · `PUT|DELETE /api/amostras/{id}` · `GET /api/estatisticas` · `GET /api/regressao?x=peneira_16&y=peneira_18`

### 3. Aplicação desktop (Java Swing)
Projeto Ant no NetBeans com os pacotes `CRUD` e `BancoDados` da pasta `app-desktop/src`, mais o driver em *Libraries*.
Ajuste a senha em `BancoDados.java` e rode `CRUD/Principal.java` (Shift + F6).

### 4. Planilha
Abra `planilha/Planilha_Qualidade_Cafe.xlsx` no Excel. Células amarelas são editáveis; o resto recalcula sozinho.

---

## Tecnologias
Java 8+ (JDK, `com.sun.net.httpserver`, JDBC) · MySQL 8 · HTML, CSS e JavaScript · [Chart.js](https://www.chartjs.org/) 4 (licença MIT, em `public/vendor/`) · Excel

## Equipe
- Nome do Autor 1 – RA
- Nome do Autor 2 – RA
- Nome do Autor 3 – RA

Projeto acadêmico, sem fins comerciais.
