-- =====================================================================================
-- SIGEA - Migration V6: Controle de Concorrência Otimista (Optimistic Locking) em Submissões
-- Migration estritamente aditiva e retrocompatível com dados de homologação.
-- Todas as submissões existentes antes desta migration recebem versão inicial 0.
-- =====================================================================================

ALTER TABLE activity_submissions
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;
