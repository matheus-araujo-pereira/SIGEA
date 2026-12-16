package br.ufs.sigea.academic.report.service;

import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.repository.ActivitySubmissionRepository;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.clazz.repository.AcademicClassRepository;
import br.ufs.sigea.academic.dashboard.dto.ClassDashboardDTO;
import br.ufs.sigea.academic.dashboard.service.ClassDashboardService;
import br.ufs.sigea.common.exception.ResourceNotFoundException;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.domain.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Fachada de serviço responsável pela orquestração, validação de acesso e delegação da exportação
 * de relatórios clínicos em PDF e dados brutos de pesquisa em CSV.
 */
@Service
@RequiredArgsConstructor
public class ReportExportService {

    private final ActivitySubmissionRepository submissionRepository;
    private final AcademicClassRepository classRepository;
    private final ClassDashboardService classDashboardService;
    private final SubmissionPdfBuilder submissionPdfBuilder;
    private final ClassBulletinPdfBuilder classBulletinPdfBuilder;
    private final ReportCsvExporter reportCsvExporter;

    /**
     * Gera o Relatório de Auditoria Clínica Individual em PDF para uma submissão discente.
     *
     * @param submissionId Identificador da submissão
     * @param currentUser  Usuário autenticado solicitante
     * @return Bytes do relatório PDF gerado
     */
    @Transactional(readOnly = true)
    public byte[] generateSubmissionAuditPdf(UUID submissionId, User currentUser) {
        ActivitySubmission sub = submissionRepository.findByIdWithDetails(submissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Submissão não encontrada: " + submissionId));

        validateSubmissionAccess(sub, currentUser);
        return submissionPdfBuilder.build(sub);
    }

    /**
     * Gera o Boletim Epidemiológico de Eventos Adversos da Turma Acadêmica em PDF,
     * considerando exclusivamente submissões efetivamente enviadas ({@code isDraft = false}).
     *
     * @param classId     Identificador da turma acadêmica
     * @param currentUser Usuário autenticado solicitante
     * @return Bytes do boletim epidemiológico em PDF
     */
    @Transactional(readOnly = true)
    public byte[] generateClassEpidemiologicalBulletinPdf(UUID classId, User currentUser) {
        AcademicClass academicClass = classRepository.findByIdWithStudents(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Turma acadêmica não encontrada: " + classId));

        validateClassAccess(academicClass, currentUser);

        List<ActivitySubmission> finalSubmissions = filterFinalSubmissions(
                submissionRepository.findFinalByClassIdWithDetails(classId));
        ClassDashboardDTO dashboard = classDashboardService.buildClassDashboard(academicClass, finalSubmissions);

        return classBulletinPdfBuilder.build(academicClass, dashboard, finalSubmissions);
    }

    /**
     * Gera a base de dados brutos da turma em CSV para pesquisas científicas e bioestatística (SPSS / R / Python),
     * excluindo rascunhos em andamento ({@code isDraft = true}).
     *
     * @param classId     Identificador da turma acadêmica
     * @param currentUser Usuário autenticado solicitante
     * @return Bytes UTF-8 com BOM do dataset CSV
     */
    @Transactional(readOnly = true)
    public byte[] generateClassResearchCsv(UUID classId, User currentUser) {
        AcademicClass academicClass = classRepository.findByIdWithStudents(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Turma acadêmica não encontrada: " + classId));

        validateClassAccess(academicClass, currentUser);

        List<ActivitySubmission> finalSubmissions = filterFinalSubmissions(
                submissionRepository.findFinalByClassIdWithDetails(classId));

        return reportCsvExporter.exportClassResearchCsv(academicClass, finalSubmissions);
    }

    private List<ActivitySubmission> filterFinalSubmissions(List<ActivitySubmission> submissions) {
        return submissions.stream()
                .filter(sub -> !Boolean.TRUE.equals(sub.getIsDraft()))
                .toList();
    }

    private void validateSubmissionAccess(ActivitySubmission sub, User user) {
        if (user.getRole() == UserRole.ADMIN) {
            return;
        }
        if (user.getRole() == UserRole.STUDENT) {
            if (!sub.getStudent().getId().equals(user.getId())) {
                throw new AccessDeniedException("Você só pode visualizar e exportar relatórios de suas próprias submissões.");
            }
            return;
        }
        User prof = sub.getActivity().getAcademicClass().getProfessor();
        if (prof == null || !prof.getId().equals(user.getId())) {
            throw new AccessDeniedException("Você não tem permissão para acessar submissões de turmas de outros docentes.");
        }
    }

    private void validateClassAccess(AcademicClass academicClass, User user) {
        if (user.getRole() == UserRole.ADMIN) {
            return;
        }
        if (user.getRole() == UserRole.PROFESSOR) {
            if (academicClass.getProfessor() == null || !academicClass.getProfessor().getId().equals(user.getId())) {
                throw new AccessDeniedException("Você não tem permissão para exportar relatórios de turmas de outros docentes.");
            }
            return;
        }
        throw new AccessDeniedException("Estudantes não têm permissão para exportar dados consolidados ou boletins da turma.");
    }
}
