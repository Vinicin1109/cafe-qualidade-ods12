-- =====================================================
-- Banco: qualidade_cafe | Tabela: amostras_cafe
-- Fonte: CELESTINO, S. M. C. Dados edafoclimáticos do DF e qualidade de café.
--        Redape/Embrapa, 2026. https://doi.org/10.48432/T4KNVL
-- Arquivo "Dados qualidade café.tab": 51 amostras (17 produtores do DF x 3 repetições)
-- ATENÇÃO: este script APAGA e recria a tabela com os 51 registros.
-- =====================================================

CREATE DATABASE IF NOT EXISTS qualidade_cafe;
USE qualidade_cafe;

DROP TABLE IF EXISTS amostras_cafe;

CREATE TABLE amostras_cafe (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    codigo_amostra    VARCHAR(20)   NOT NULL,  -- código do produtor/amostra
    teor_agua         DECIMAL(5,2),            -- g/100g
    solidos_soluveis  DECIMAL(5,2),            -- °Brix
    cloreto           DECIMAL(7,5),            -- %
    cafeina           DECIMAL(5,2),            -- % base seca
    acido_clorogenico DECIMAL(5,2),            -- % base seca
    peneira_16        DECIMAL(5,2),            -- % retido na peneira 16
    peneira_17        DECIMAL(5,2),            -- % retido na peneira 17
    peneira_18        DECIMAL(5,2),            -- % retido na peneira 18
    peneira_19        DECIMAL(5,2)             -- % retido na peneira 19
);

INSERT INTO amostras_cafe
    (codigo_amostra, teor_agua, solidos_soluveis, cloreto, cafeina, acido_clorogenico,
     peneira_16, peneira_17, peneira_18, peneira_19)
VALUES
    ('AG24-001', 11.1, 35.0, 0.03035, 0.85, 3.89, 35.5, 32.2, 6.8, 0.9),
    ('AG24-001', 11.2, 37.5, 0.02519, 0.86, 3.74, 39.3, 32.2, 7.3, 1.4),
    ('AG24-001', 11.0, 35.0, 0.02261, 0.78, 3.78, 46.3, 28.8, 6.3, 1.1),
    ('AG24-002', 11.3, 27.5, 0.02441, 0.86, 4.68, 28.1, 44.7, 22.0, 4.5),
    ('AG24-002', 11.3, 32.5, 0.03696, 0.85, 4.59, 27.8, 41.7, 22.8, 5.7),
    ('AG24-002', 11.2, 32.5, 0.01501, 0.80, 4.62, 21.0, 38.3, 25.3, 3.4),
    ('AG24-003', 11.8, 25.0, 0.02451, 1.01, 4.73, 48.4, 30.0, 1.4, 0.0),
    ('AG24-003', 11.4, 32.5, 0.01483, 1.11, 4.69, 51.6, 19.7, 1.6, 0.6),
    ('AG24-003', 11.5, 32.5, 0.01617, 1.07, 4.72, 47.1, 41.8, 1.0, 0.0),
    ('AG24-004', 11.4, 30.0, 0.01309, 1.04, 3.99, 31.0, 42.8, 17.6, 2.6),
    ('AG24-004', 11.2, 35.0, 0.00803, 1.02, 4.04, 33.7, 44.3, 14.9, 1.5),
    ('AG24-004', 11.4, 32.5, 0.00777, 1.09, 4.14, 32.2, 39.9, 17.3, 2.8),
    ('AG24-005', 11.0, 37.5, 0.01690, 0.84, 3.82, 86.7, 9.9, 0.0, 0.0),
    ('AG24-005', 11.0, 35.0, 0.02813, 0.82, 3.78, 87.4, 8.2, 0.0, 0.0),
    ('AG24-005', 11.2, 37.5, 0.01480, 0.79, 3.56, 90.2, 7.8, 0.0, 0.0),
    ('AG24-006', 10.4, 37.5, 0.02972, 1.07, 3.89, 42.4, 35.1, 0.3, 2.1),
    ('AG24-006', 10.5, 32.5, 0.02809, 0.98, 3.79, 46.1, 34.7, 0.0, 2.5),
    ('AG24-006', 10.6, 37.5, 0.03298, 1.09, 3.76, 42.3, 35.1, 0.0, 3.2),
    ('AG24-007', 11.2, 27.5, 0.02482, 0.79, 3.65, 36.0, 33.7, 18.7, 9.7),
    ('AG24-007', 11.1, 30.0, 0.03152, 0.73, 3.61, 32.4, 31.0, 16.8, 8.7),
    ('AG24-007', 11.3, 37.5, 0.03355, 0.69, 3.64, 33.3, 34.6, 20.3, 9.2),
    ('AG24-008', 11.2, 27.5, 0.02516, 1.09, 3.96, 13.0, 44.9, 32.7, 0.0),
    ('AG24-008', 11.1, 30.0, 0.02438, 1.07, 3.90, 12.2, 44.6, 34.0, 0.0),
    ('AG24-008', 11.3, 30.0, 0.02310, 1.02, 3.92, 9.9, 41.8, 37.1, 0.0),
    ('AG24-009', 11.1, 25.0, 0.02631, 0.96, 3.77, 39.6, 45.2, 11.6, 1.3),
    ('AG24-009', 11.1, 30.0, 0.03403, 0.92, 3.72, 38.7, 48.8, 11.6, 1.8),
    ('AG24-009', 11.1, 27.5, 0.02120, 0.94, 3.74, 39.3, 44.4, 11.6, 2.2),
    ('AG24-010', 10.8, 30.0, 0.02610, 0.91, 4.29, 80.5, 10.9, 0.7, 0.0),
    ('AG24-010', 10.9, 35.0, 0.02475, 0.92, 4.23, 76.7, 11.4, 0.0, 0.0),
    ('AG24-010', 10.9, 30.0, 0.03135, 0.93, 4.35, 80.7, 8.1, 0.0, 0.0),
    ('AG24-011', 11.8, 27.5, 0.03413, 0.74, 4.59, 33.8, 40.3, 13.6, 1.2),
    ('AG24-011', 11.9, 30.0, 0.03195, 0.69, 4.57, 37.6, 41.2, 14.6, 1.2),
    ('AG24-011', 11.8, 35.0, 0.02886, 0.72, 4.50, 36.3, 37.7, 14.6, 0.9),
    ('AG24-012', 10.9, 32.5, 0.01200, 1.19, 4.15, 78.5, 10.5, 1.1, 0.0),
    ('AG24-012', 10.8, 27.5, 0.01241, 1.16, 4.06, 62.8, 11.5, 1.3, 0.0),
    ('AG24-012', 10.8, 30.0, 0.01115, 1.13, 4.18, 79.3, 10.1, 1.0, 0.0),
    ('AG24-013', 11.9, 30.0, 0.01418, 0.89, 4.66, 33.9, 0.3, 0.0, 0.2),
    ('AG24-013', 11.9, 22.5, 0.01401, 0.85, 4.59, 35.3, 20.9, 7.7, 0.5),
    ('AG24-013', 11.5, 30.0, 0.01148, 0.96, 4.61, 37.3, 0.8, 0.0, 0.0),
    ('AG24-014', 11.3, 30.0, 0.01987, 0.98, 4.58, 23.8, 16.6, 20.4, 15.4),
    ('AG24-014', 11.0, 35.0, 0.01908, 0.93, 4.53, 22.9, 17.7, 21.0, 18.0),
    ('AG24-014', 11.1, 30.0, 0.01801, 1.02, 4.54, 26.3, 13.9, 19.3, 20.7),
    ('AG24-015', 11.1, 40.0, 0.02286, 0.80, 3.72, 44.7, 38.9, 10.2, 1.4),
    ('AG24-015', 11.2, 37.5, 0.02309, 0.76, 3.69, 42.6, 38.1, 14.1, 1.6),
    ('AG24-015', 11.2, 37.5, 0.02469, 0.73, 3.64, 41.9, 39.6, 12.9, 2.1),
    ('AG24-016', 11.2, 27.5, 0.01972, 0.88, 4.73, 39.6, 37.7, 14.3, 2.0),
    ('AG24-016', 11.3, 25.0, 0.01505, 0.89, 4.67, 41.9, 37.1, 10.6, 3.0),
    ('AG24-016', 11.4, 32.5, 0.01684, 0.94, 4.77, 38.8, 39.1, 14.4, 2.7),
    ('AG24-017', 11.0, 35.0, 0.02259, 0.88, 5.11, 60.1, 28.7, 5.9, 2.7),
    ('AG24-017', 11.1, 35.0, 0.02550, 0.80, 4.86, 43.8, 28.4, 14.7, 5.0),
    ('AG24-017', 11.0, 37.5, 0.02475, 0.91, 4.97, 57.2, 27.8, 10.7, 1.1);

-- Conferência: deve retornar 51
SELECT COUNT(*) AS total_amostras FROM amostras_cafe;

-- =====================================================
-- Consultas de apoio à análise estatística
-- =====================================================

-- Resumo descritivo direto no MySQL (desvio e variância amostrais)
SELECT 'peneira_16' AS variavel, COUNT(peneira_16) AS n, ROUND(AVG(peneira_16),4) AS media,
       MIN(peneira_16) AS minimo, MAX(peneira_16) AS maximo, MAX(peneira_16)-MIN(peneira_16) AS amplitude,
       ROUND(VAR_SAMP(peneira_16),4) AS variancia, ROUND(STDDEV_SAMP(peneira_16),4) AS desvio_padrao
FROM amostras_cafe
UNION ALL
SELECT 'peneira_18', COUNT(peneira_18), ROUND(AVG(peneira_18),4), MIN(peneira_18), MAX(peneira_18),
       MAX(peneira_18)-MIN(peneira_18), ROUND(VAR_SAMP(peneira_18),4), ROUND(STDDEV_SAMP(peneira_18),4)
FROM amostras_cafe;

-- Média por produtor (para comparar desigualdades entre propriedades)
SELECT codigo_amostra,
       ROUND(AVG(peneira_16),2) AS media_peneira_16,
       ROUND(AVG(peneira_18),2) AS media_peneira_18,
       ROUND(AVG(cafeina),2)    AS media_cafeina
FROM amostras_cafe
GROUP BY codigo_amostra
ORDER BY codigo_amostra;

-- Pares (X, Y) usados na regressão linear
SELECT peneira_16 AS x, peneira_18 AS y FROM amostras_cafe;
