-- =====================================================================
-- ESTATÍSTICAS CALCULADAS DIRETAMENTE NO MYSQL (MySQL 8 ou superior)
-- Banco: qualidade_cafe | Tabela: amostras_cafe (51 amostras)
-- Use para mostrar à professora que os resultados do Java batem com o banco.
-- Dica: no Workbench, coloque o cursor em UMA consulta e use Ctrl+Enter
--       para executar só ela (o raio com o "I").
-- =====================================================================
USE qualidade_cafe;

-- ---------------------------------------------------------------------
-- 1) MÉDIA, MÍNIMO, MÁXIMO, AMPLITUDE, VARIÂNCIA e DESVIO PADRÃO
--    (VAR_SAMP / STDDEV_SAMP = amostrais, divisor n - 1, igual ao Java)
-- ---------------------------------------------------------------------
SELECT 'Peneira 16' AS variavel,
       COUNT(peneira_16)                        AS n,
       ROUND(AVG(peneira_16), 4)                AS media,
       MIN(peneira_16)                          AS minimo,
       MAX(peneira_16)                          AS maximo,
       MAX(peneira_16) - MIN(peneira_16)        AS amplitude,
       ROUND(VAR_SAMP(peneira_16), 4)           AS variancia,
       ROUND(STDDEV_SAMP(peneira_16), 4)        AS desvio_padrao,
       ROUND(STDDEV_SAMP(peneira_16) / AVG(peneira_16) * 100, 2) AS cv_percentual
FROM amostras_cafe
UNION ALL
SELECT 'Peneira 18', COUNT(peneira_18), ROUND(AVG(peneira_18), 4), MIN(peneira_18), MAX(peneira_18),
       MAX(peneira_18) - MIN(peneira_18), ROUND(VAR_SAMP(peneira_18), 4), ROUND(STDDEV_SAMP(peneira_18), 4),
       ROUND(STDDEV_SAMP(peneira_18) / AVG(peneira_18) * 100, 2)
FROM amostras_cafe
UNION ALL
SELECT 'Cafeína', COUNT(cafeina), ROUND(AVG(cafeina), 4), MIN(cafeina), MAX(cafeina),
       MAX(cafeina) - MIN(cafeina), ROUND(VAR_SAMP(cafeina), 4), ROUND(STDDEV_SAMP(cafeina), 4),
       ROUND(STDDEV_SAMP(cafeina) / AVG(cafeina) * 100, 2)
FROM amostras_cafe
UNION ALL
SELECT 'Teor de água', COUNT(teor_agua), ROUND(AVG(teor_agua), 4), MIN(teor_agua), MAX(teor_agua),
       MAX(teor_agua) - MIN(teor_agua), ROUND(VAR_SAMP(teor_agua), 4), ROUND(STDDEV_SAMP(teor_agua), 4),
       ROUND(STDDEV_SAMP(teor_agua) / AVG(teor_agua) * 100, 2)
FROM amostras_cafe;

-- ---------------------------------------------------------------------
-- 2) MEDIANA da peneira 16 (valor do meio depois de ordenar)
--    n = 51 é ímpar, então a mediana é o 26º valor
-- ---------------------------------------------------------------------
SELECT ROUND(AVG(peneira_16), 4) AS mediana_peneira_16
FROM (
    SELECT peneira_16,
           ROW_NUMBER() OVER (ORDER BY peneira_16) AS posicao,
           COUNT(*) OVER ()                         AS total
    FROM amostras_cafe
) ordenado
WHERE posicao IN (FLOOR((total + 1) / 2), CEIL((total + 1) / 2));

-- ---------------------------------------------------------------------
-- 3) MODA: valores que mais se repetem
-- ---------------------------------------------------------------------
-- Peneira 18 (moda = 0.00, aparece 9 vezes)
SELECT peneira_18 AS valor, COUNT(*) AS repeticoes
FROM amostras_cafe
GROUP BY peneira_18
ORDER BY repeticoes DESC, valor
LIMIT 5;

-- Sólidos solúveis (moda = 30.00, aparece 13 vezes)
SELECT solidos_soluveis AS valor, COUNT(*) AS repeticoes
FROM amostras_cafe
GROUP BY solidos_soluveis
ORDER BY repeticoes DESC, valor
LIMIT 5;

-- ---------------------------------------------------------------------
-- 4) TABELA DE FREQUÊNCIA da peneira 16 (Sturges: k = 7 classes)
--    amplitude de classe h = (máx - mín) / 7
-- ---------------------------------------------------------------------
SELECT classe,
       CONCAT(ROUND(minimo + (classe - 1) * h, 2), ' |- ', ROUND(minimo + classe * h, 2)) AS intervalo,
       COUNT(*)                                       AS fi,
       ROUND(COUNT(*) / total * 100, 2)               AS fr_percentual,
       SUM(COUNT(*)) OVER (ORDER BY classe)           AS Fi_acumulada
FROM (
    SELECT LEAST(FLOOR((peneira_16 - lim.minimo) / lim.h) + 1, 7) AS classe,
           lim.minimo, lim.h, lim.total
    FROM amostras_cafe,
         (SELECT MIN(peneira_16) AS minimo,
                 (MAX(peneira_16) - MIN(peneira_16)) / 7 AS h,
                 COUNT(*) AS total
          FROM amostras_cafe) lim
) t
GROUP BY classe, minimo, h, total
ORDER BY classe;

-- ---------------------------------------------------------------------
-- 5) DESIGUALDADE ENTRE PRODUTORES: média por produtor
-- ---------------------------------------------------------------------
SELECT codigo_amostra,
       ROUND(AVG(peneira_16), 2) AS media_peneira_16,
       ROUND(AVG(peneira_18), 2) AS media_peneira_18
FROM amostras_cafe
GROUP BY codigo_amostra
ORDER BY media_peneira_18 DESC;

-- Maior e menor média da peneira 16
SELECT MAX(media) AS maior_media, MIN(media) AS menor_media,
       ROUND(MAX(media) - MIN(media), 2) AS diferenca,
       ROUND(MAX(media) / MIN(media), 1) AS vezes
FROM (SELECT codigo_amostra, AVG(peneira_16) AS media
      FROM amostras_cafe GROUP BY codigo_amostra) m;

-- ---------------------------------------------------------------------
-- 6) REGRESSÃO LINEAR: Y = peneira_18, X = peneira_16
--    a = (nΣxy − ΣxΣy) / (nΣx² − (Σx)²)
--    b = ȳ − a·x̄
--    r = (nΣxy − ΣxΣy) / √[(nΣx² − (Σx)²)(nΣy² − (Σy)²)]
-- ---------------------------------------------------------------------
SELECT n,
       ROUND(a, 4)                    AS coef_angular_a,
       ROUND(sy / n - a * sx / n, 4)  AS coef_linear_b,
       ROUND(r, 4)                    AS correlacao_r,
       ROUND(r * r, 4)                AS r_quadrado
FROM (
    SELECT n, sx, sy,
           (n * sxy - sx * sy) / (n * sxx - sx * sx) AS a,
           (n * sxy - sx * sy) / SQRT((n * sxx - sx * sx) * (n * syy - sy * sy)) AS r
    FROM (
        SELECT COUNT(*)                     AS n,
               SUM(peneira_16)              AS sx,
               SUM(peneira_18)              AS sy,
               SUM(peneira_16 * peneira_18) AS sxy,
               SUM(peneira_16 * peneira_16) AS sxx,
               SUM(peneira_18 * peneira_18) AS syy
        FROM amostras_cafe
    ) somas
) calc;
-- Resultado esperado: a = -0.3833 | b = 27.9148 | r = -0.7803 | R² = 0.6089
