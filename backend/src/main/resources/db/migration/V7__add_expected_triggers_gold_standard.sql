-- =====================================================================================
-- SIGEA - Migration V7: Gabarito Clínico Opcional (Padrão-Ouro IHI-GTT)
-- Migration estritamente aditiva e retrocompatível com registros existentes.
-- =====================================================================================

ALTER TABLE clinical_case_templates
    ADD COLUMN IF NOT EXISTS expected_triggers JSONB NULL;

ALTER TABLE activities
    ADD COLUMN IF NOT EXISTS expected_triggers JSONB NULL;

COMMENT ON COLUMN clinical_case_templates.expected_triggers IS
    'Gabarito clínico opcional (Padrão-Ouro IHI-GTT) com gatilhos esperados, gravidade NCC MERP e racional clínico (restrito a docentes/admins)';

COMMENT ON COLUMN activities.expected_triggers IS
    'Gabarito clínico opcional (Padrão-Ouro IHI-GTT) herdado ou customizado para análise de concordância diagnóstica na correção docente (jamais exposto a discentes)';
