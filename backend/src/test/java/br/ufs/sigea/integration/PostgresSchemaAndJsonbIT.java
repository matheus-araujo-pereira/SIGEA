package br.ufs.sigea.integration;

import br.ufs.sigea.academic.activity.domain.Activity;
import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.ClinicalCaseData;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.QualityToolsData;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.clinical.domain.ClinicalCaseTemplate;
import br.ufs.sigea.academic.clinical.repository.ClinicalCaseTemplateRepository;
import br.ufs.sigea.gtt.module.domain.GttModule;
import br.ufs.sigea.gtt.module.repository.GttModuleRepository;
import br.ufs.sigea.gtt.severity.domain.HarmSeverity;
import br.ufs.sigea.gtt.severity.repository.HarmSeverityRepository;
import br.ufs.sigea.gtt.trigger.domain.GttTrigger;
import br.ufs.sigea.gtt.trigger.repository.GttTriggerRepository;
import br.ufs.sigea.user.domain.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes de integração reais contra PostgreSQL 16 validando o ciclo completo das migrations
 * Flyway (V1–V6), carga canônica IHI-GTT/NCC MERP/Templates, persistência e consulta nativa JSONB,
 * índices GIN e disparo real dos triggers PL/pgSQL de {@code updated_at}.
 */
class PostgresSchemaAndJsonbIT extends AbstractPostgresIntegrationTest {

    @Autowired
    private GttModuleRepository gttModuleRepository;

    @Autowired
    private GttTriggerRepository gttTriggerRepository;

    @Autowired
    private HarmSeverityRepository harmSeverityRepository;

    @Autowired
    private ClinicalCaseTemplateRepository clinicalCaseTemplateRepository;

    @Test
    @DisplayName("Deve executar migrations Flyway V1–V6 limpas e validar 6 módulos, 53 gatilhos IHI-GTT, 9 gravidades NCC MERP e 6 templates clínicos")
    void shouldApplyFlywayMigrationsV1ToV6AndSeedCanonicalGttBaseline() {
        List<String> appliedVersions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );
        Integer failedMigrations = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = false",
                Integer.class
        );

        assertThat(failedMigrations).isZero();
        assertThat(appliedVersions).containsExactly("1", "2", "3", "4", "5", "6");

        List<GttModule> modules = gttModuleRepository.findAll();
        assertThat(modules).hasSize(6);
        assertThat(modules)
                .extracting(GttModule::getCode)
                .containsExactlyInAnyOrder("CUIDADOS", "MEDICACAO", "CIRURGICO", "UTI", "PERINATAL", "URGENCIA");
        assertThat(modules).allMatch(m -> Boolean.TRUE.equals(m.getIsActive()));

        List<GttTrigger> triggers = gttTriggerRepository.findAll();
        assertThat(triggers).hasSize(53);
        assertThat(triggers).allMatch(t -> Boolean.TRUE.equals(t.getIsActive()));

        Map<String, Long> triggersByModule = jdbcTemplate.query(
                """
                SELECT m.code AS module_code, COUNT(t.id) AS total
                FROM gtt_modules m
                JOIN gtt_triggers t ON t.module_id = m.id
                GROUP BY m.code
                """,
                (rs, rowNum) -> Map.entry(rs.getString("module_code"), rs.getLong("total"))
        ).stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        assertThat(triggersByModule)
                .containsEntry("CUIDADOS", 15L)
                .containsEntry("MEDICACAO", 13L)
                .containsEntry("CIRURGICO", 11L)
                .containsEntry("UTI", 4L)
                .containsEntry("PERINATAL", 8L)
                .containsEntry("URGENCIA", 2L);

        List<HarmSeverity> severities = harmSeverityRepository.findAll();
        assertThat(severities).hasSize(9);
        assertThat(severities)
                .extracting(HarmSeverity::getCategoryLetter)
                .containsExactlyInAnyOrder("A", "B", "C", "D", "E", "F", "G", "H", "I");
        assertThat(severities.stream().filter(s -> Boolean.FALSE.equals(s.getIsHarm())).map(HarmSeverity::getCategoryLetter))
                .containsExactlyInAnyOrder("A", "B", "C", "D");
        assertThat(severities.stream().filter(s -> Boolean.TRUE.equals(s.getIsHarm())).map(HarmSeverity::getCategoryLetter))
                .containsExactlyInAnyOrder("E", "F", "G", "H", "I");

        List<ClinicalCaseTemplate> templates = clinicalCaseTemplateRepository.findAll();
        assertThat(templates).hasSize(6);
        assertThat(templates).allSatisfy(template -> {
            assertThat(template.isSystemTemplate()).isTrue();
            assertThat(template.getClinicalCaseData()).isNotNull();
            assertThat(template.getClinicalCaseData().getPatientName()).isNotBlank();
            assertThat(template.getClinicalCaseData().getEvolutionNotes()).isNotEmpty();
            assertThat(template.getClinicalCaseData().getEvolutionNotes().getFirst().getNote()).isNotBlank();
            assertThat(template.getClinicalCaseData().getPrescriptions()).isNotEmpty();
            assertThat(template.getClinicalCaseData().getLabExams()).isNotEmpty();
            assertThat(template.getClinicalCaseData().getLabExams().getFirst().getReferenceValue()).isNotBlank();
            assertThat(template.getClinicalCaseData().getProcedures()).isNotEmpty();
            assertThat(template.getClinicalCaseData().getProcedures().getFirst().getDescription()).isNotBlank();
        });
    }

    @Test
    @DisplayName("Deve possuir os 4 índices GIN no catálogo PostgreSQL e disparar os triggers PL/pgSQL de updated_at em SQL direto")
    void shouldHaveGinIndexesAndFirePlpgsqlUpdatedAtTriggers() {
        Map<String, String> ginIndexes = jdbcTemplate.query(
                """
                SELECT indexname, indexdef
                FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname IN (
                      'idx_activities_case_data_gin',
                      'idx_submissions_triggers_gin',
                      'idx_submissions_quality_tools_gin',
                      'idx_clinical_case_templates_data_gin'
                  )
                """,
                (rs, rowNum) -> Map.entry(rs.getString("indexname"), rs.getString("indexdef"))
        ).stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        assertThat(ginIndexes).hasSize(4);
        assertThat(ginIndexes.get("idx_activities_case_data_gin")).containsIgnoringCase("USING gin (clinical_case_data)");
        assertThat(ginIndexes.get("idx_submissions_triggers_gin")).containsIgnoringCase("USING gin (identified_triggers)");
        assertThat(ginIndexes.get("idx_submissions_quality_tools_gin")).containsIgnoringCase("USING gin (quality_tools_data)");
        assertThat(ginIndexes.get("idx_clinical_case_templates_data_gin")).containsIgnoringCase("USING gin (clinical_case_data)");

        List<String> triggers = jdbcTemplate.queryForList(
                """
                SELECT t.tgname
                FROM pg_trigger t
                JOIN pg_class c ON c.oid = t.tgrelid
                WHERE NOT t.tgisinternal
                  AND t.tgname IN ('trg_users_updated_at', 'trg_clinical_case_templates_updated_at')
                """,
                String.class
        );
        assertThat(triggers).containsExactlyInAnyOrder(
                "trg_users_updated_at",
                "trg_clinical_case_templates_updated_at"
        );

        UUID userId = UUID.randomUUID();
        UUID templateId = UUID.randomUUID();
        Instant pastTimestamp = Instant.parse("2020-01-01T00:00:00Z");

        try {
            // INSERT explícito com updated_at antigo (não dispara BEFORE UPDATE)
            jdbcTemplate.update(
                    """
                    INSERT INTO users (id, full_name, email, password_hash, role, registration_number, is_active, must_change_password, created_at, updated_at)
                    VALUES (?, ?, ?, ?, 'PROFESSOR'::user_role, NULL, TRUE, FALSE, ?, ?)
                    """,
                    userId,
                    "Docente Trigger Test",
                    "trigger.user." + shortId() + "@academico.ufs.br",
                    passwordEncoder.encode("Senha123!"),
                    Timestamp.from(pastTimestamp),
                    Timestamp.from(pastTimestamp)
            );

            jdbcTemplate.update(
                    """
                    INSERT INTO clinical_case_templates (id, title, description, module_code, primary_trigger_code, expected_severity, clinical_case_data, is_system_template, created_at, updated_at)
                    VALUES (?, ?, ?, 'M', 'M5', 'F', '{"patientName":"Paciente Trigger","patientDays":4}'::jsonb, FALSE, ?, ?)
                    """,
                    templateId,
                    "Template Trigger Test",
                    "Validação direta de trigger PL/pgSQL updated_at",
                    Timestamp.from(pastTimestamp),
                    Timestamp.from(pastTimestamp)
            );

            Timestamp userBefore = jdbcTemplate.queryForObject(
                    "SELECT updated_at FROM users WHERE id = ?", Timestamp.class, userId);
            Timestamp templateBefore = jdbcTemplate.queryForObject(
                    "SELECT updated_at FROM clinical_case_templates WHERE id = ?", Timestamp.class, templateId);

            assertThat(userBefore.toInstant()).isEqualTo(pastTimestamp);
            assertThat(templateBefore.toInstant()).isEqualTo(pastTimestamp);

            // UPDATE SQL direto (sem passar pelo @PreUpdate do JPA) para provar disparo real do trigger PL/pgSQL
            jdbcTemplate.update("UPDATE users SET full_name = ? WHERE id = ?", "Docente Trigger Atualizado", userId);
            jdbcTemplate.update("UPDATE clinical_case_templates SET title = ? WHERE id = ?", "Template Trigger Atualizado", templateId);

            Timestamp userAfter = jdbcTemplate.queryForObject(
                    "SELECT updated_at FROM users WHERE id = ?", Timestamp.class, userId);
            Timestamp templateAfter = jdbcTemplate.queryForObject(
                    "SELECT updated_at FROM clinical_case_templates WHERE id = ?", Timestamp.class, templateId);

            assertThat(userAfter.toInstant()).isAfter(pastTimestamp.plusSeconds(3600));
            assertThat(templateAfter.toInstant()).isAfter(pastTimestamp.plusSeconds(3600));
        } finally {
            jdbcTemplate.update("DELETE FROM clinical_case_templates WHERE id = ?", templateId);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", userId);
        }
    }

    @Test
    @DisplayName("Deve persistir e consultar colunas JSONB (prontuário, gatilhos e 6 ferramentas da qualidade) com operadores nativos PostgreSQL")
    void shouldPersistAndQueryJsonbColumnsWithPostgresOperators() {
        User professor = persistProfessor("prof.jsonb");
        User student = persistStudent("aluno.jsonb");
        AcademicClass academicClass = persistClass(professor, Set.of(student));

        String uniquePatientName = "Maria Ficticia JSONB " + shortId();
        ClinicalCaseData clinicalCase = buildSampleClinicalCase(uniquePatientName, 8);
        Activity activity = persistActivity(academicClass, "Atividade JSONB " + shortId(), clinicalCase);

        QualityToolsData qualityTools = buildCompleteSixQualityTools();
        List<IdentifiedTriggerData> triggers = List.of(
                IdentifiedTriggerData.builder()
                        .triggerCode("M5")
                        .moduleCode("M")
                        .triggerName("Elevação de ureia ou creatinina sérica para valor duas vezes superior ao basal")
                        .isHarm(true)
                        .harmSeverityLetter("F")
                        .clinicalJustification("Creatinina elevou-se de 1.0 para 4.2 mg/dL durante uso de vancomicina.")
                        .build()
        );

        ActivitySubmission submission = submissionRepository.saveAndFlush(ActivitySubmission.builder()
                .activity(activity)
                .student(student)
                .identifiedTriggers(triggers)
                .qualityToolsData(qualityTools)
                .isDraft(false)
                .build());

        try {
            // Verificação JPA round-trip das estruturas JSONB
            ActivitySubmission reloaded = submissionRepository.findByIdWithDetails(submission.getId()).orElseThrow();
            assertThat(reloaded.getActivity().getClinicalCaseData().getPatientName()).isEqualTo(uniquePatientName);
            assertThat(reloaded.getActivity().getClinicalCaseData().getPatientDays()).isEqualTo(8);
            assertThat(reloaded.getIdentifiedTriggers()).hasSize(1);
            assertThat(reloaded.getIdentifiedTriggers().getFirst().getTriggerCode()).isEqualTo("M5");
            assertThat(reloaded.getQualityToolsData().getIshikawa().getCentralProblem())
                    .isEqualTo("Nefrotoxicidade por ausência de monitoramento sérico");
            assertThat(reloaded.getQualityToolsData().getPdca().getPlan())
                    .isEqualTo("Estabelecer meta de 100% de dosagem sérica no terceiro dia");
            assertThat(reloaded.getQualityToolsData().getSwot().getStrengths())
                    .containsExactly("Núcleo de Segurança do Paciente atuante");
            assertThat(reloaded.getQualityToolsData().getBrainstormingNotes()).hasSize(2);

            // Consultas nativas PostgreSQL utilizando operadores JSONB (->>, ->, @>)
            Integer activityMatchCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM activities
                    WHERE id = ?
                      AND clinical_case_data ->> 'patientName' = ?
                      AND clinical_case_data @> '{"patientDays": 8}'::jsonb
                    """,
                    Integer.class,
                    activity.getId(),
                    uniquePatientName
            );
            assertThat(activityMatchCount).isEqualTo(1);

            Integer triggerMatchCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM activity_submissions
                    WHERE id = ?
                      AND identified_triggers @> '[{"triggerCode": "M5", "harmSeverityLetter": "F", "isHarm": true}]'::jsonb
                    """,
                    Integer.class,
                    submission.getId()
            );
            assertThat(triggerMatchCount).isEqualTo(1);

            Integer qualityToolsMatchCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM activity_submissions
                    WHERE id = ?
                      AND quality_tools_data -> 'ishikawa' ->> 'centralProblem' = ?
                      AND quality_tools_data -> 'pdca' ->> 'actPhase' = ?
                      AND quality_tools_data @> '{"brainstormingNotes": ["Checklist beira-leito para drogas nefrotóxicas"]}'::jsonb
                    """,
                    Integer.class,
                    submission.getId(),
                    "Nefrotoxicidade por ausência de monitoramento sérico",
                    "Padronizar gatilho automático de alerta laboratorial"
            );
            assertThat(qualityToolsMatchCount).isEqualTo(1);
        } finally {
            submissionRepository.deleteById(submission.getId());
            activityRepository.deleteById(activity.getId());
            academicClassRepository.deleteById(academicClass.getId());
            userRepository.deleteById(student.getId());
            userRepository.deleteById(professor.getId());
        }
    }
}
