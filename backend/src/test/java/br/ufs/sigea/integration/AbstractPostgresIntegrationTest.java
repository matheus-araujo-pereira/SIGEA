package br.ufs.sigea.integration;

import br.ufs.sigea.academic.activity.domain.Activity;
import br.ufs.sigea.academic.activity.domain.data.ClinicalCaseData;
import br.ufs.sigea.academic.activity.domain.data.EvolutionNoteData;
import br.ufs.sigea.academic.activity.domain.data.FiveWTwoHItemData;
import br.ufs.sigea.academic.activity.domain.data.GutItemData;
import br.ufs.sigea.academic.activity.domain.data.IshikawaData;
import br.ufs.sigea.academic.activity.domain.data.LabExamData;
import br.ufs.sigea.academic.activity.domain.data.PdcaData;
import br.ufs.sigea.academic.activity.domain.data.PrescriptionData;
import br.ufs.sigea.academic.activity.domain.data.ProcedureData;
import br.ufs.sigea.academic.activity.domain.data.QualityToolsData;
import br.ufs.sigea.academic.activity.domain.data.SwotData;
import br.ufs.sigea.academic.activity.repository.ActivityRepository;
import br.ufs.sigea.academic.activity.repository.ActivitySubmissionRepository;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.clazz.repository.AcademicClassRepository;
import br.ufs.sigea.auth.service.JwtTokenService;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.domain.UserRole;
import br.ufs.sigea.user.repository.UserRepository;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Classe base para testes de integração reais contra PostgreSQL 16 (via Testcontainers).
 * <p>
 * Utiliza o padrão Singleton Container para compartilhar uma única instância {@code postgres:16-alpine}
 * e o mesmo contexto Spring Boot entre todas as classes {@code *IT}, validando Flyway V1–V6,
 * {@code ddl-auto=validate}, tipos nativos JSONB/ENUM, índices GIN, triggers PL/pgSQL e
 * concorrência otimista em condições equivalentes à homologação.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractPostgresIntegrationTest {

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"))
                    .withDatabaseName("sigea_it")
                    .withUsername("sigea_it")
                    .withPassword("sigea_it_password");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void registerPostgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.flyway.baseline-on-migrate", () -> "false");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    @Autowired
    protected TestRestTemplate restTemplate;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected JwtTokenService jwtTokenService;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected AcademicClassRepository academicClassRepository;

    @Autowired
    protected ActivityRepository activityRepository;

    @Autowired
    protected ActivitySubmissionRepository submissionRepository;

    protected User persistProfessor(String prefix) {
        String suffix = shortId();
        return userRepository.saveAndFlush(User.builder()
                .fullName("Prof. Integração " + suffix)
                .email(prefix + "." + suffix + "@academico.ufs.br")
                .passwordHash(passwordEncoder.encode("SenhaForte123!"))
                .role(UserRole.PROFESSOR)
                .registrationNumber(null)
                .isActive(true)
                .mustChangePassword(false)
                .build());
    }

    protected User persistStudent(String prefix) {
        String suffix = shortId();
        return userRepository.saveAndFlush(User.builder()
                .fullName("Discente Integração " + suffix)
                .email(prefix + "." + suffix + "@academico.ufs.br")
                .passwordHash(passwordEncoder.encode("SenhaForte123!"))
                .role(UserRole.STUDENT)
                .registrationNumber("2026" + suffix.toUpperCase())
                .isActive(true)
                .mustChangePassword(false)
                .build());
    }

    protected AcademicClass persistClass(User professor, Set<User> students) {
        String suffix = shortId().toUpperCase();
        return academicClassRepository.saveAndFlush(AcademicClass.builder()
                .subjectName("Enfermagem Hospitalar IT " + suffix)
                .classCode("T" + suffix.substring(0, 4))
                .academicPeriod("2026.2")
                .professor(professor)
                .isClosed(false)
                .students(new HashSet<>(students))
                .build());
    }

    protected Activity persistActivity(AcademicClass academicClass, String title, ClinicalCaseData clinicalCaseData) {
        return activityRepository.saveAndFlush(Activity.builder()
                .academicClass(academicClass)
                .title(title)
                .description("Atividade de auditoria clínica simulada para validação de integração PostgreSQL.")
                .clinicalCaseData(clinicalCaseData)
                .deadline(Instant.now().plus(7, ChronoUnit.DAYS))
                .build());
    }

    protected ClinicalCaseData buildSampleClinicalCase(String patientName, int patientDays) {
        return ClinicalCaseData.builder()
                .patientName(patientName)
                .age(64)
                .gender("Feminino")
                .bed("Leito 12 - UTI Adulto")
                .admissionDate("2026-04-10")
                .patientDays(patientDays)
                .admissionNotes("Paciente fictícia admitida para tratamento de sepse pulmonar com monitorização intensiva.")
                .evolutionNotes(List.of(
                        EvolutionNoteData.builder()
                                .dateTime("2026-04-11 08:30")
                                .professionalRole("Enfermeiro Assistencial")
                                .note("Queda do débito urinário e elevação súbita de creatinina após esquema antimicrobiano.")
                                .build()
                ))
                .prescriptions(List.of(
                        PrescriptionData.builder()
                                .medication("Vancomicina 1g")
                                .dosage("1g")
                                .route("EV")
                                .frequency("12/12h")
                                .administrationCheck("Administrado às 08:00")
                                .build()
                ))
                .labExams(List.of(
                        LabExamData.builder()
                                .examName("Creatinina Sérica")
                                .result("4.2 mg/dL")
                                .referenceValue("0.6 - 1.1 mg/dL")
                                .date("2026-04-12")
                                .build()
                ))
                .procedures(List.of(
                        ProcedureData.builder()
                                .procedureName("Cateterismo Venoso Central")
                                .description("Punção em veia jugular interna direita guiada por ultrassom.")
                                .date("2026-04-10")
                                .build()
                ))
                .build();
    }

    protected QualityToolsData buildCompleteSixQualityTools() {
        return QualityToolsData.builder()
                .ishikawa(IshikawaData.builder()
                        .centralProblem("Nefrotoxicidade por ausência de monitoramento sérico")
                        .methodCauses(List.of("Ausência de protocolo de vancocinemia de vale"))
                        .machineCauses(List.of("Bomba de infusão sem alerta de dose cumulativa"))
                        .measurementCauses(List.of("Atraso na checagem diária de creatinina"))
                        .environmentCauses(List.of("Superlotação na unidade de terapia intensiva"))
                        .manpowerCauses(List.of("Sobrecarga de plantão noturno"))
                        .materialCauses(List.of("Falta de etiqueta de alerta nefrotóxico"))
                        .build())
                .gutItems(List.of(
                        GutItemData.builder()
                                .problem("Monitorização tardia da função renal")
                                .gravity(5)
                                .urgency(4)
                                .trend(4)
                                .build()
                ))
                .fiveWTwoHItems(List.of(
                        FiveWTwoHItemData.builder()
                                .what("Implantar protocolo de vancocinemia em 48h")
                                .why("Prevenir injúria renal aguda evitável")
                                .where("UTI Adulto")
                                .who("Farmácia Clínica e Enfermagem")
                                .when("30 dias")
                                .how("Atualização de POP e alerta no prontuário")
                                .howMuch("Sem custo adicional")
                                .build()
                ))
                .pdca(PdcaData.builder()
                        .plan("Estabelecer meta de 100% de dosagem sérica no terceiro dia")
                        .doPhase("Treinar equipes assistenciais no protocolo revisado")
                        .checkPhase("Auditar mensalmente prescrições de antimicrobianos nefrotóxicos")
                        .actPhase("Padronizar gatilho automático de alerta laboratorial")
                        .build())
                .swot(SwotData.builder()
                        .strengths(List.of("Núcleo de Segurança do Paciente atuante"))
                        .weaknesses(List.of("Integração manual entre laboratório e prescrição"))
                        .opportunities(List.of("Adoção sistemática da metodologia IHI-GTT"))
                        .threats(List.of("Alta rotatividade de profissionais em plantões"))
                        .build())
                .brainstormingNotes(List.of(
                        "Checklist beira-leito para drogas nefrotóxicas",
                        "Notificação automática de creatinina maior que 2x o basal"
                ))
                .build();
    }

    protected HttpHeaders bearerHeaders(User user) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtTokenService.generateToken(user));
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    protected String extractPdfText(byte[] pdfBytes) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (PdfReader reader = new PdfReader(pdfBytes)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                sb.append(extractor.getTextFromPage(page)).append('\n');
            }
        }
        return sb.toString();
    }

    protected String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
