package br.ufs.sigea.integration;

import br.ufs.sigea.academic.activity.domain.Activity;
import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.QualityToolsData;
import br.ufs.sigea.academic.activity.dto.SubmissionCreateDTO;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.user.domain.User;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Testes de integração reais contra PostgreSQL 16 validando o controle de concorrência otimista
 * ({@code @Version} na coluna {@code version} criada pela V6) em {@link ActivitySubmission}
 * com retorno HTTP 409 Conflict em edições concorrentes.
 */
class SubmissionConcurrencyIT extends AbstractPostgresIntegrationTest {

    @Test
    @DisplayName("Deve retornar HTTP 409 Conflict ao salvar rascunho com versão defasada após edição concorrente no PostgreSQL")
    void shouldReturnHttp409ConflictOnStaleVersionConcurrentEdit() {
        User professor = persistProfessor("prof.conc.seq");
        User student = persistStudent("aluno.conc.seq");
        AcademicClass academicClass = persistClass(professor, Set.of(student));
        Activity activity = persistActivity(
                academicClass,
                "Atividade Concorrência Sequencial " + shortId(),
                buildSampleClinicalCase("Paciente Concorrência A", 5)
        );

        String endpoint = "/api/academic/activities/" + activity.getId() + "/submissions";

        try {
            // 1. Criação inicial do rascunho -> versão 0
            SubmissionCreateDTO initialDraft = buildDraftDto("Anotação inicial", null);
            ResponseEntity<JsonNode> firstResponse = restTemplate.exchange(
                    endpoint,
                    HttpMethod.POST,
                    new HttpEntity<>(initialDraft, bearerHeaders(student)),
                    JsonNode.class
            );

            assertThat(firstResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(firstResponse.getBody()).isNotNull();
            long versionZero = firstResponse.getBody().path("data").path("version").asLong(-1);
            assertThat(versionZero).isEqualTo(0L);

            // 2. Aba A atualiza com version = 0 -> sucesso (201) e incrementa version para 1 no PostgreSQL
            SubmissionCreateDTO tabAEdit = buildDraftDto("Edição vencedora da Aba A", 0L);
            ResponseEntity<JsonNode> tabAResponse = restTemplate.exchange(
                    endpoint,
                    HttpMethod.POST,
                    new HttpEntity<>(tabAEdit, bearerHeaders(student)),
                    JsonNode.class
            );

            assertThat(tabAResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(tabAResponse.getBody()).isNotNull();
            assertThat(tabAResponse.getBody().path("data").path("version").asLong(-1)).isEqualTo(1L);

            // 3. Aba B tenta salvar com version = 0 (defasada) -> HTTP 409 Conflict
            SubmissionCreateDTO tabBStaleEdit = buildDraftDto("Edição obsoleta da Aba B", 0L);
            ResponseEntity<JsonNode> tabBResponse = restTemplate.exchange(
                    endpoint,
                    HttpMethod.POST,
                    new HttpEntity<>(tabBStaleEdit, bearerHeaders(student)),
                    JsonNode.class
            );

            assertThat(tabBResponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(tabBResponse.getBody()).isNotNull();
            assertThat(tabBResponse.getBody().path("success").asBoolean(true)).isFalse();
            assertThat(tabBResponse.getBody().path("status").asInt()).isEqualTo(409);

            // 4. Persiste intacta a versão 1 gravada pela Aba A (zero perda de dados)
            ActivitySubmission persisted = submissionRepository
                    .findByActivityIdAndStudentId(activity.getId(), student.getId())
                    .orElseThrow();
            assertThat(persisted.getVersion()).isEqualTo(1L);
            assertThat(persisted.getQualityToolsData().getBrainstormingNotes())
                    .containsExactly("Edição vencedora da Aba A");
        } finally {
            cleanupActivityGraph(activity, academicClass, student, professor);
        }
    }

    @Test
    @DisplayName("Deve resolver duas requisições HTTP simultâneas sobre o mesmo rascunho com exatamente um 201 Created e um 409 Conflict")
    void shouldReturnOne201AndOne409UnderRealParallelHttpRequests() throws Exception {
        User professor = persistProfessor("prof.conc.par");
        User student = persistStudent("aluno.conc.par");
        AcademicClass academicClass = persistClass(professor, Set.of(student));
        Activity activity = persistActivity(
                academicClass,
                "Atividade Concorrência Paralela " + shortId(),
                buildSampleClinicalCase("Paciente Concorrência Paralela", 6)
        );

        String endpoint = "/api/academic/activities/" + activity.getId() + "/submissions";

        try {
            // Cria rascunho inicial na versão 0
            ResponseEntity<JsonNode> created = restTemplate.exchange(
                    endpoint,
                    HttpMethod.POST,
                    new HttpEntity<>(buildDraftDto("Base v0", null), bearerHeaders(student)),
                    JsonNode.class
            );
            assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(created.getBody().path("data").path("version").asLong(-1)).isEqualTo(0L);

            CountDownLatch readyLatch = new CountDownLatch(2);
            CountDownLatch startGate = new CountDownLatch(1);
            ExecutorService executor = Executors.newFixedThreadPool(2);

            try {
                Future<ResponseEntity<JsonNode>> req1 = executor.submit(() -> {
                    readyLatch.countDown();
                    startGate.await(5, TimeUnit.SECONDS);
                    return restTemplate.exchange(
                            endpoint,
                            HttpMethod.POST,
                            new HttpEntity<>(buildDraftDto("Sessão paralela 1", 0L), bearerHeaders(student)),
                            JsonNode.class
                    );
                });

                Future<ResponseEntity<JsonNode>> req2 = executor.submit(() -> {
                    readyLatch.countDown();
                    startGate.await(5, TimeUnit.SECONDS);
                    return restTemplate.exchange(
                            endpoint,
                            HttpMethod.POST,
                            new HttpEntity<>(buildDraftDto("Sessão paralela 2", 0L), bearerHeaders(student)),
                            JsonNode.class
                    );
                });

                assertThat(readyLatch.await(5, TimeUnit.SECONDS)).isTrue();
                startGate.countDown();

                List<HttpStatus> statuses = new ArrayList<>();
                statuses.add(HttpStatus.valueOf(req1.get(15, TimeUnit.SECONDS).getStatusCode().value()));
                statuses.add(HttpStatus.valueOf(req2.get(15, TimeUnit.SECONDS).getStatusCode().value()));

                assertThat(statuses).containsExactlyInAnyOrder(HttpStatus.CREATED, HttpStatus.CONFLICT);

                ActivitySubmission persisted = submissionRepository
                        .findByActivityIdAndStudentId(activity.getId(), student.getId())
                        .orElseThrow();
                assertThat(persisted.getVersion()).isEqualTo(1L);
            } finally {
                executor.shutdownNow();
            }
        } finally {
            cleanupActivityGraph(activity, academicClass, student, professor);
        }
    }

    @Test
    @DisplayName("Deve disparar ObjectOptimisticLockingFailureException diretamente via @Version do Hibernate no PostgreSQL")
    void shouldTriggerHibernateOptimisticLockingExceptionOnPostgreSql() {
        User professor = persistProfessor("prof.conc.jpa");
        User student = persistStudent("aluno.conc.jpa");
        AcademicClass academicClass = persistClass(professor, Set.of(student));
        Activity activity = persistActivity(
                academicClass,
                "Atividade Optimistic Lock JPA " + shortId(),
                buildSampleClinicalCase("Paciente Lock JPA", 4)
        );

        try {
            ActivitySubmission initial = submissionRepository.saveAndFlush(ActivitySubmission.builder()
                    .activity(activity)
                    .student(student)
                    .identifiedTriggers(List.of())
                    .qualityToolsData(QualityToolsData.builder()
                            .brainstormingNotes(List.of("Versão inicial"))
                            .build())
                    .isDraft(true)
                    .build());

            // Duas leituras independentes obtêm a mesma entidade desanexada com version = 0
            ActivitySubmission firstReader = submissionRepository.findById(initial.getId()).orElseThrow();
            ActivitySubmission secondReader = submissionRepository.findById(initial.getId()).orElseThrow();

            assertThat(firstReader.getVersion()).isEqualTo(0L);
            assertThat(secondReader.getVersion()).isEqualTo(0L);

            // Primeira gravação vence e incrementa version para 1 no PostgreSQL
            firstReader.setQualityToolsData(QualityToolsData.builder()
                    .brainstormingNotes(List.of("Alteração concorrente 1"))
                    .build());
            ActivitySubmission updated = submissionRepository.saveAndFlush(firstReader);
            assertThat(updated.getVersion()).isEqualTo(1L);

            // Segunda gravação com entidade defasada (version = 0) falha no @Version do Hibernate/PostgreSQL
            secondReader.setQualityToolsData(QualityToolsData.builder()
                    .brainstormingNotes(List.of("Alteração concorrente 2"))
                    .build());

            assertThatThrownBy(() -> submissionRepository.saveAndFlush(secondReader))
                    .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        } finally {
            cleanupActivityGraph(activity, academicClass, student, professor);
        }
    }

    private SubmissionCreateDTO buildDraftDto(String brainstormingNote, Long version) {
        return SubmissionCreateDTO.builder()
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("C7")
                                .moduleCode("C")
                                .triggerName("Queda do paciente")
                                .isHarm(false)
                                .harmSeverityLetter("C")
                                .clinicalJustification("")
                                .build()
                ))
                .qualityToolsData(QualityToolsData.builder()
                        .brainstormingNotes(List.of(brainstormingNote))
                        .build())
                .isDraft(true)
                .version(version)
                .build();
    }

    private void cleanupActivityGraph(Activity activity, AcademicClass academicClass, User student, User professor) {
        submissionRepository.findByActivityId(activity.getId())
                .forEach(sub -> submissionRepository.deleteById(sub.getId()));
        activityRepository.deleteById(activity.getId());
        academicClassRepository.deleteById(academicClass.getId());
        userRepository.deleteById(student.getId());
        userRepository.deleteById(professor.getId());
    }
}
