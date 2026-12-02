-- =====================================================================
-- 03 - DIAGNÓSTICO DE QUALIDADE (Gestão da Qualidade + ODS 12)
-- Banco: qualidade_cafe | Requer o script 01_criar_banco.sql
--
-- Cria:
--   * tabela parametros_qualidade  -> limites que definem o que é FALHA
--   * view   vw_produtor           -> médias por produtor e indicadores
--   * view   vw_diagnostico        -> OK/FALHA por critério, total e situação
-- Os mesmos critérios são usados na planilha e na aplicação Web.
-- =====================================================================
USE qualidade_cafe;

-- ---------------------------------------------------------------------
-- Parâmetros (podem ser alterados com UPDATE)
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS parametros_qualidade;
CREATE TABLE parametros_qualidade (
    codigo     CHAR(2)       PRIMARY KEY,   -- F1..F5
    descricao  VARCHAR(80)   NOT NULL,
    limite     DECIMAL(6,2)  NOT NULL,
    unidade    VARCHAR(10)   NOT NULL,
    regra      VARCHAR(120)  NOT NULL
);

INSERT INTO parametros_qualidade VALUES
('F1', 'Umidade acima do limite',                 12.50, 'g/100 g', 'FALHA se média do teor de água > limite'),
('F2', 'Poucos grãos graúdos (P17-P19)',          50.00, '%',       'FALHA se média de P17+P18+P19 < limite'),
('F3', 'Sólidos solúveis abaixo do mínimo',       27.90, '°Brix',   'FALHA se média de sólidos solúveis < limite (média - 1 DP)'),
('F4', 'Lote desuniforme',                        10.00, 'p.p.',    'FALHA se (máx - mín) da peneira 16 entre repetições > limite'),
('F5', 'Baixo aproveitamento dos grãos (ODS 12)', 80.00, '%',       'FALHA se média de P16+P17+P18+P19 < limite');

-- ---------------------------------------------------------------------
-- Indicadores por produtor
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW vw_produtor AS
SELECT codigo_amostra                                              AS produtor,
       COUNT(*)                                                    AS amostras,
       ROUND(AVG(teor_agua), 2)                                    AS media_agua,
       ROUND(AVG(solidos_soluveis), 2)                             AS media_solidos,
       ROUND(AVG(peneira_17 + peneira_18 + peneira_19), 2)         AS graudos,
       ROUND(AVG(peneira_16 + peneira_17 + peneira_18 + peneira_19), 2) AS aproveitamento,
       ROUND(100 - AVG(peneira_16 + peneira_17 + peneira_18 + peneira_19), 2) AS perda_graos_miudos,
       MAX(peneira_16) - MIN(peneira_16)                           AS amplitude_p16
FROM amostras_cafe
GROUP BY codigo_amostra;

-- ---------------------------------------------------------------------
-- Diagnóstico: compara cada produtor com os parâmetros
-- ---------------------------------------------------------------------
CREATE OR REPLACE VIEW vw_diagnostico AS
SELECT d.*,
       (d.f1 = 'FALHA') + (d.f2 = 'FALHA') + (d.f3 = 'FALHA') + (d.f4 = 'FALHA') + (d.f5 = 'FALHA') AS total_falhas,
       CASE
         WHEN (d.f1 = 'FALHA') + (d.f2 = 'FALHA') + (d.f3 = 'FALHA') + (d.f4 = 'FALHA') + (d.f5 = 'FALHA') >= 2 THEN 'Crítico'
         WHEN (d.f1 = 'FALHA') + (d.f2 = 'FALHA') + (d.f3 = 'FALHA') + (d.f4 = 'FALHA') + (d.f5 = 'FALHA') = 1 THEN 'Atenção'
         ELSE 'Conforme'
       END AS situacao
FROM (
    SELECT p.*,
           IF(p.media_agua     > (SELECT limite FROM parametros_qualidade WHERE codigo = 'F1'), 'FALHA', 'OK') AS f1,
           IF(p.graudos        < (SELECT limite FROM parametros_qualidade WHERE codigo = 'F2'), 'FALHA', 'OK') AS f2,
           IF(p.media_solidos  < (SELECT limite FROM parametros_qualidade WHERE codigo = 'F3'), 'FALHA', 'OK') AS f3,
           IF(p.amplitude_p16  > (SELECT limite FROM parametros_qualidade WHERE codigo = 'F4'), 'FALHA', 'OK') AS f4,
           IF(p.aproveitamento < (SELECT limite FROM parametros_qualidade WHERE codigo = 'F5'), 'FALHA', 'OK') AS f5
    FROM vw_produtor p
) d;

-- ---------------------------------------------------------------------
-- Consultas para o relatório
-- ---------------------------------------------------------------------

-- 1) Diagnóstico completo, do produtor mais crítico para o menos crítico
SELECT produtor, aproveitamento, graudos, f1, f2, f3, f4, f5, total_falhas, situacao
FROM vw_diagnostico
ORDER BY total_falhas DESC, aproveitamento ASC;

-- 2) Quantos produtores em cada situação
SELECT situacao, COUNT(*) AS produtores
FROM vw_diagnostico
GROUP BY situacao;

-- 3) Pareto: ocorrências de cada falha
SELECT 'F1 Umidade' AS falha, SUM(f1 = 'FALHA') AS ocorrencias FROM vw_diagnostico
UNION ALL SELECT 'F2 Graúdos',       SUM(f2 = 'FALHA') FROM vw_diagnostico
UNION ALL SELECT 'F3 Sólidos',       SUM(f3 = 'FALHA') FROM vw_diagnostico
UNION ALL SELECT 'F4 Uniformidade',  SUM(f4 = 'FALHA') FROM vw_diagnostico
UNION ALL SELECT 'F5 Aproveitamento', SUM(f5 = 'FALHA') FROM vw_diagnostico
ORDER BY ocorrencias DESC;

-- 4) Indicadores ODS 12 da comunidade
SELECT ROUND(AVG(aproveitamento), 2)     AS aproveitamento_medio,
       ROUND(AVG(perda_graos_miudos), 2) AS perda_media,
       SUM(f5 = 'FALHA')                 AS produtores_abaixo_da_meta,
       MIN(aproveitamento)               AS pior_aproveitamento,
       MAX(aproveitamento)               AS melhor_aproveitamento
FROM vw_diagnostico;
