package br.ufs.sigea.integration;

import br.ufs.sigea.academic.activity.domain.Activity;
import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.ClinicalCaseData;
import br.ufs.sigea.academic.activity.domain.data.ExpectedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.QualityToolsData;
import br.ufs.sigea.academic.activity.dto.ActivityCreateDTO;
import br.ufs.sigea.academic.activity.dto.SubmissionCreateDTO;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.clinical.domain.ClinicalCaseTemplate;
import br.ufs.sigea.academic.clinical.dto.ClinicalCaseTemplateCreateDTO;
import br.ufs.sigea.academic.clinical.repository.ClinicalCaseTemplateRepository;
import br.ufs.sigea.gtt.module.domain.GttModule;
import br.ufs.sigea.gtt.module.repository.GttModuleRepository;
import br.ufs.sigea.gtt.severity.domain.HarmSeverity;
import br.ufs.sigea.gtt.severity.repository.HarmSeverityRepository;
import br.ufs.sigea.gtt.trigger.domain.GttTrigger;
import br.ufs.sigea.gtt.trigger.repository.GttTriggerRepository;
import br.ufs.sigea.user.domain.User;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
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
    @DisplayName("Deve executar migrations Flyway V1–V7 limpas e validar 6 módulos, 53 gatilhos IHI-GTT, 9 gravidades NCC MERP e 6 templates clínicos")
    void shouldApplyFlywayMigrationsV1ToV7AndSeedCanonicalGttBaseline() {
        List<String> appliedVersions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true AND version IS NOT NULL ORDER BY installed_rank",
                String.class
        );
        Integer failedMigrations = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = false",
                Integer.class
        );

        assertThat(failedMigrations).isZero();
        assertThat(appliedVersions).containsExactly("1", "2", "3", "4", "5", "6", "7");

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

    @Test
    @DisplayName("Deve persistir gabarito padrão-ouro (V7) no PostgreSQL 16, isolá-lo de STUDENT e calcular concordância para PROFESSOR")
    void shouldPersistV7GoldStandardAndIsolateExpectedTriggersFromStudent() {
        User professor = persistProfessor("prof.gold");
        User student = persistStudent("aluno.gold");
        AcademicClass academicClass = persistClass(professor, Set.of(student));
        UUID createdTemplateId = null;
        UUID createdActivityId = null;
        UUID createdSubmissionId = null;

        try {
            // 1. Docente cria template com gabarito padrão-ouro
            ClinicalCaseTemplateCreateDTO templateDto = ClinicalCaseTemplateCreateDTO.builder()
                    .title("Template Gabarito V7 " + shortId())
                    .description("Validação de isolamento do gabarito")
                    .moduleCode("M")
                    .primaryTriggerCode("M5")
                    .expectedSeverity("F")
                    .clinicalCaseData(buildSampleClinicalCase("Paciente Template V7", 5))
                    .expectedTriggers(List.of(
                            ExpectedTriggerData.builder()
                                    .triggerCode("m5")
                                    .expectedSeverityCode("f")
                                    .clinicalRationale("Elevação de creatinina > 2x")
                                    .build(),
                            ExpectedTriggerData.builder()
                                    .triggerCode("c7")
                                    .expectedSeverityCode("e")
                                    .clinicalRationale("Queda com dano leve")
                                    .build()
                    ))
                    .build();

            ResponseEntity<JsonNode> templateResp = restTemplate.exchange(
                    "/api/academic/clinical-cases/templates",
                    HttpMethod.POST,
                    new HttpEntity<>(templateDto, bearerHeaders(professor)),
                    JsonNode.class
            );
            assertThat(templateResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            createdTemplateId = UUID.fromString(templateResp.getBody().path("data").path("id").asText());
            assertThat(templateResp.getBody().path("data").path("expectedTriggers")).hasSize(2);

            // STUDENT consulta o mesmo template -> expectedTriggers omitido
            ResponseEntity<JsonNode> studentTemplateResp = restTemplate.exchange(
                    "/api/academic/clinical-cases/templates/" + createdTemplateId,
                    HttpMethod.GET,
                    new HttpEntity<>(bearerHeaders(student)),
                    JsonNode.class
            );
            assertThat(studentTemplateResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(studentTemplateResp.getBody().path("data").has("expectedTriggers")).isFalse();
            assertThat(studentTemplateResp.getBody().path("data").has("primaryTriggerCode")).isFalse();
            assertThat(studentTemplateResp.getBody().path("data").has("expectedSeverity")).isFalse();

            // STUDENT lista templates -> nenhum item expõe gabarito nem campos legados
            ResponseEntity<JsonNode> studentListResp = restTemplate.exchange(
                    "/api/academic/clinical-cases/templates",
                    HttpMethod.GET,
                    new HttpEntity<>(bearerHeaders(student)),
                    JsonNode.class
            );
            assertThat(studentListResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            for (JsonNode item : studentListResp.getBody().path("data")) {
                assertThat(item.has("expectedTriggers")).isFalse();
                assertThat(item.has("primaryTriggerCode")).isFalse();
                assertThat(item.has("expectedSeverity")).isFalse();
            }

            // PROFESSOR continua recebendo os campos legados e o gabarito
            ResponseEntity<JsonNode> profTemplateResp = restTemplate.exchange(
                    "/api/academic/clinical-cases/templates/" + createdTemplateId,
                    HttpMethod.GET,
                    new HttpEntity<>(bearerHeaders(professor)),
                    JsonNode.class
            );
            assertThat(profTemplateResp.getBody().path("data").path("primaryTriggerCode").asText()).isEqualTo("M5");
            assertThat(profTemplateResp.getBody().path("data").path("expectedSeverity").asText()).isEqualTo("F");
            assertThat(profTemplateResp.getBody().path("data").path("expectedTriggers")).hasSize(2);

            // 2. Docente cria atividade com gabarito padrão-ouro
            ActivityCreateDTO activityDto = ActivityCreateDTO.builder()
                    .classId(academicClass.getId())
                    .title("Atividade Gabarito V7 " + shortId())
                    .description("Instruções da atividade com gabarito")
                    .clinicalCaseData(buildSampleClinicalCase("Paciente Atividade V7", 6))
                    .deadline(Instant.now().plus(5, ChronoUnit.DAYS))
                    .expectedTriggers(templateDto.getExpectedTriggers())
                    .build();

            ResponseEntity<JsonNode> profActivityResp = restTemplate.exchange(
                    "/api/academic/activities",
                    HttpMethod.POST,
                    new HttpEntity<>(activityDto, bearerHeaders(professor)),
                    JsonNode.class
            );
            assertThat(profActivityResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            createdActivityId = UUID.fromString(profActivityResp.getBody().path("data").path("id").asText());
            assertThat(profActivityResp.getBody().path("data").path("expectedTriggers")).hasSize(2);

            // Valida persistência JSONB nativa na coluna V7 do PostgreSQL 16
            Integer pgCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM activities
                    WHERE id = ?
                      AND expected_triggers @> '[{"triggerCode": "M5", "expectedSeverityCode": "F"}]'::jsonb
                    """,
                    Integer.class,
                    createdActivityId
            );
            assertThat(pgCount).isEqualTo(1);

            // STUDENT consulta a atividade -> expectedTriggers jamais exposto
            ResponseEntity<JsonNode> studentActivityResp = restTemplate.exchange(
                    "/api/academic/activities/" + createdActivityId,
                    HttpMethod.GET,
                    new HttpEntity<>(bearerHeaders(student)),
                    JsonNode.class
            );
            assertThat(studentActivityResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(studentActivityResp.getBody().path("data").has("expectedTriggers")).isFalse();

            // 3. STUDENT envia submissão (1 acerto M5/F, 1 extra S1/E, 1 omissão C7)
            SubmissionCreateDTO submissionDto = SubmissionCreateDTO.builder()
                    .identifiedTriggers(List.of(
                            IdentifiedTriggerData.builder()
                                    .triggerCode("M5")
                                    .moduleCode("M")
                                    .triggerName("Elevação de creatinina")
                                    .isHarm(true)
                                    .harmSeverityLetter("F")
                                    .clinicalJustification("Creatinina subiu após vancomicina.")
                                    .build(),
                            IdentifiedTriggerData.builder()
                                    .triggerCode("S1")
                                    .moduleCode("S")
                                    .triggerName("Retorno à cirurgia")
                                    .isHarm(true)
                                    .harmSeverityLetter("E")
                                    .clinicalJustification("Suspeita adicional.")
                                    .build()
                    ))
                    .qualityToolsData(buildCompleteSixQualityTools())
                    .isDraft(false)
                    .build();

            ResponseEntity<JsonNode> submitResp = restTemplate.exchange(
                    "/api/academic/activities/" + createdActivityId + "/submissions",
                    HttpMethod.POST,
                    new HttpEntity<>(submissionDto, bearerHeaders(student)),
                    JsonNode.class
            );
            assertThat(submitResp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            createdSubmissionId = UUID.fromString(submitResp.getBody().path("data").path("id").asText());
            assertThat(submitResp.getBody().path("data").has("diagnosticConcordance")).isFalse();

            // STUDENT consulta submissão -> diagnosticConcordance omitido
            ResponseEntity<JsonNode> studentSubResp = restTemplate.exchange(
                    "/api/academic/submissions/" + createdSubmissionId,
                    HttpMethod.GET,
                    new HttpEntity<>(bearerHeaders(student)),
                    JsonNode.class
            );
            assertThat(studentSubResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(studentSubResp.getBody().path("data").has("diagnosticConcordance")).isFalse();

            // PROFESSOR consulta submissão -> diagnosticConcordance completo calculado
            ResponseEntity<JsonNode> profSubResp = restTemplate.exchange(
                    "/api/academic/submissions/" + createdSubmissionId,
                    HttpMethod.GET,
                    new HttpEntity<>(bearerHeaders(professor)),
                    JsonNode.class
            );
            assertThat(profSubResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            JsonNode concordance = profSubResp.getBody().path("data").path("diagnosticConcordance");
            assertThat(concordance.isMissingNode()).isFalse();
            assertThat(concordance.path("truePositiveCount").asInt()).isEqualTo(1);
            assertThat(concordance.path("falsePositiveCount").asInt()).isEqualTo(1);
            assertThat(concordance.path("falseNegativeCount").asInt()).isEqualTo(1);
            assertThat(concordance.path("severityMatchCount").asInt()).isEqualTo(1);
            assertThat(concordance.path("severityConcordancePercent").asDouble()).isEqualTo(100.0);
            assertThat(concordance.path("precisionPercent").asDouble()).isEqualTo(50.0);
            assertThat(concordance.path("recallPercent").asDouble()).isEqualTo(50.0);
            assertThat(concordance.path("f1ScorePercent").asDouble()).isEqualTo(50.0);
        } finally {
            if (createdSubmissionId != null) {
                submissionRepository.deleteById(createdSubmissionId);
            }
            if (createdActivityId != null) {
                activityRepository.deleteById(createdActivityId);
            }
            if (createdTemplateId != null) {
                clinicalCaseTemplateRepository.deleteById(createdTemplateId);
            }
            academicClassRepository.deleteById(academicClass.getId());
            userRepository.deleteById(student.getId());
            userRepository.deleteById(professor.getId());
        }
    }

    @Test
    @DisplayName("Deve retornar módulos ordenados alfabeticamente por nome, gravidades de A a I e gatilhos em ordenação natural no catálogo e na listagem paginada")
    void shouldReturnGttModulesAlphabeticallyAndTriggersInNaturalAlphanumericOrder() {
        User professor = persistProfessor("prof.sort");

        try {
            HttpEntity<Void> authEntity = new HttpEntity<>(bearerHeaders(professor));

            // 1. Módulos GTT: catálogo e listagem paginada padrão em ordem alfabética por nome
            List<String> expectedModuleNames = List.of(
                    "Cirúrgico",
                    "Cuidados",
                    "Cuidados Intensivos/Terapia Intensiva",
                    "Medicação",
                    "Perinatal",
                    "Serviço de Urgência/Pronto Atendimento"
            );

            ResponseEntity<JsonNode> modulesCatalogResp = restTemplate.exchange(
                    "/api/gtt/modules/catalog", HttpMethod.GET, authEntity, JsonNode.class);
            assertThat(modulesCatalogResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(extractFieldValues(modulesCatalogResp.getBody().path("data"), "name"))
                    .containsExactlyElementsOf(expectedModuleNames);

            ResponseEntity<JsonNode> modulesPageResp = restTemplate.exchange(
                    "/api/gtt/modules", HttpMethod.GET, authEntity, JsonNode.class);
            assertThat(modulesPageResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(extractFieldValues(modulesPageResp.getBody().path("data").path("content"), "name"))
                    .containsExactlyElementsOf(expectedModuleNames);

            // 2. Gravidades NCC MERP: guia e listagem paginada ordenados de A a I
            List<String> expectedSeverities = List.of("A", "B", "C", "D", "E", "F", "G", "H", "I");

            ResponseEntity<JsonNode> severitiesGuideResp = restTemplate.exchange(
                    "/api/gtt/severities/guide", HttpMethod.GET, authEntity, JsonNode.class);
            assertThat(severitiesGuideResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(extractFieldValues(severitiesGuideResp.getBody().path("data"), "categoryLetter"))
                    .containsExactlyElementsOf(expectedSeverities);

            ResponseEntity<JsonNode> severitiesPageResp = restTemplate.exchange(
                    "/api/gtt/severities", HttpMethod.GET, authEntity, JsonNode.class);
            assertThat(severitiesPageResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(extractFieldValues(severitiesPageResp.getBody().path("data").path("content"), "categoryLetter"))
                    .containsExactlyElementsOf(expectedSeverities);

            // 3. Gatilhos GTT: catálogo completo (53 itens) em ordem natural alfanumérica
            List<String> expectedAllTriggerCodes = new ArrayList<>();
            for (int i = 1; i <= 15; i++) expectedAllTriggerCodes.add("C" + i);
            for (int i = 1; i <= 2; i++) expectedAllTriggerCodes.add("E" + i);
            for (int i = 1; i <= 4; i++) expectedAllTriggerCodes.add("I" + i);
            for (int i = 1; i <= 13; i++) expectedAllTriggerCodes.add("M" + i);
            for (int i = 1; i <= 8; i++) expectedAllTriggerCodes.add("P" + i);
            for (int i = 1; i <= 11; i++) expectedAllTriggerCodes.add("S" + i);

            ResponseEntity<JsonNode> triggersCatalogResp = restTemplate.exchange(
                    "/api/gtt/triggers/catalog", HttpMethod.GET, authEntity, JsonNode.class);
            assertThat(triggersCatalogResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(extractFieldValues(triggersCatalogResp.getBody().path("data"), "code"))
                    .containsExactlyElementsOf(expectedAllTriggerCodes);

            // Catálogo filtrado por módulo Cuidados: C1..C15 em ordem natural
            UUID cuidadosId = gttModuleRepository.findByCodeIgnoreCase("CUIDADOS").orElseThrow().getId();
            ResponseEntity<JsonNode> cuidadosCatalogResp = restTemplate.exchange(
                    "/api/gtt/triggers/catalog?moduleId=" + cuidadosId, HttpMethod.GET, authEntity, JsonNode.class);
            assertThat(cuidadosCatalogResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(extractFieldValues(cuidadosCatalogResp.getBody().path("data"), "code"))
                    .containsExactly("C1", "C2", "C3", "C4", "C5", "C6", "C7", "C8", "C9", "C10", "C11", "C12", "C13", "C14", "C15");

            // 4. Gatilhos GTT paginados (Gestão GTT): padrão, sort=code,asc e sort=code,desc
            ResponseEntity<JsonNode> triggersPage0Resp = restTemplate.exchange(
                    "/api/gtt/triggers?page=0&size=10", HttpMethod.GET, authEntity, JsonNode.class);
            assertThat(triggersPage0Resp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(extractFieldValues(triggersPage0Resp.getBody().path("data").path("content"), "code"))
                    .containsExactly("C1", "C2", "C3", "C4", "C5", "C6", "C7", "C8", "C9", "C10");

            ResponseEntity<JsonNode> triggersPage1Resp = restTemplate.exchange(
                    "/api/gtt/triggers?page=1&size=10&sort=code,asc", HttpMethod.GET, authEntity, JsonNode.class);
            assertThat(triggersPage1Resp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(extractFieldValues(triggersPage1Resp.getBody().path("data").path("content"), "code"))
                    .containsExactly("C11", "C12", "C13", "C14", "C15", "E1", "E2", "I1", "I2", "I3");

            ResponseEntity<JsonNode> triggersDescResp = restTemplate.exchange(
                    "/api/gtt/triggers?page=0&size=10&sort=code,desc", HttpMethod.GET, authEntity, JsonNode.class);
            assertThat(triggersDescResp.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(extractFieldValues(triggersDescResp.getBody().path("data").path("content"), "code"))
                    .containsExactly("S11", "S10", "S9", "S8", "S7", "S6", "S5", "S4", "S3", "S2");
        } finally {
            userRepository.deleteById(professor.getId());
        }
    }

    private List<String> extractFieldValues(JsonNode arrayNode, String fieldName) {
        List<String> values = new ArrayList<>();
        for (JsonNode item : arrayNode) {
            values.add(item.path(fieldName).asText());
        }
        return values;
    }
}
