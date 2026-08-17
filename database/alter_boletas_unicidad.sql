-- Alinear unicidad de boletas con la regla de negocio:
-- un numero_boleta puede repetirse solo si valor_boleta es distinto.
--
-- El log de cargue muestra:
--   duplicate key value violates unique constraint "uk_boletas_numero_boleta"
-- Eso significa que PostgreSQL TODAVIA tiene UNIQUE (numero_boleta).
-- El backend ya valida UNIQUE (numero_boleta, valor_boleta).
--
-- Ejecutar contra la base soportes_pago. No borra datos.
-- Si uk_boletas_numero_valor ya existe, el segundo bloque no hace nada.

ALTER TABLE public.boletas DROP CONSTRAINT IF EXISTS uk_boletas_numero_boleta;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'uk_boletas_numero_valor'
          AND conrelid = 'public.boletas'::regclass
    ) THEN
        ALTER TABLE public.boletas
            ADD CONSTRAINT uk_boletas_numero_valor UNIQUE (numero_boleta, valor_boleta);
    END IF;
END
$$;
