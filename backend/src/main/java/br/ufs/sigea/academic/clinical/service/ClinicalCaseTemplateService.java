package br.ufs.sigea.academic.clinical.service;

import br.ufs.sigea.academic.activity.service.DiagnosticConcordanceCalculator;
import br.ufs.sigea.academic.clinical.domain.ClinicalCaseTemplate;
import br.ufs.sigea.academic.clinical.dto.ClinicalCaseTemplateCreateDTO;
import br.ufs.sigea.academic.clinical.dto.ClinicalCaseTemplateResponseDTO;
import br.ufs.sigea.academic.clinical.dto.ClinicalCaseTemplateUpdateDTO;
import br.ufs.sigea.academic.clinical.mapper.ClinicalCaseTemplateMapper;
import br.ufs.sigea.academic.clinical.repository.ClinicalCaseTemplateRepository;
import br.ufs.sigea.common.exception.BusinessException;
import br.ufs.sigea.common.exception.ResourceNotFoundException;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.domain.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Serviço de regras de negócio para gestão de Modelos de Casos Clínicos Simulados.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClinicalCaseTemplateService {

    private final ClinicalCaseTemplateRepository repository;
    private final ClinicalCaseTemplateMapper templateMapper;
    private final DiagnosticConcordanceCalculator concordanceCalculator;

    /**
     * Lista todos os modelos de casos clínicos cadastrados, com filtro opcional por módulo GTT.
     *
     * @param moduleCode  Código do módulo GTT (opcional)
     * @param currentUser Usuário autenticado solicitante (restringe gabarito padrão-ouro a docentes/admins)
     * @return Lista de modelos encontrados
     */
    @Transactional(readOnly = true)
    public List<ClinicalCaseTemplateResponseDTO> listTemplates(String moduleCode, User currentUser) {
        List<ClinicalCaseTemplate> templates;
        if (moduleCode != null && !moduleCode.isBlank()) {
            templates = repository.findByModuleCodeOrderByCreatedAtDesc(moduleCode.trim().toUpperCase());
        } else {
            templates = repository.findAllByOrderByCreatedAtDesc();
        }
        return templates.stream().map(template -> toAuthorizedDTO(template, currentUser)).toList();
    }

    /**
     * Busca um modelo de caso clínico específico por identificador UUID.
     *
     * @param id          Identificador do modelo
     * @param currentUser Usuário autenticado solicitante (restringe gabarito padrão-ouro a docentes/admins)
     * @return Dados detalhados do modelo
     */
    @Transactional(readOnly = true)
    public ClinicalCaseTemplateResponseDTO getTemplateById(UUID id, User currentUser) {
        ClinicalCaseTemplate template = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Modelo de caso clínico não encontrado: " + id));
        return toAuthorizedDTO(template, currentUser);
    }

    /**
     * Cria um novo modelo de caso clínico customizado associado ao usuário logado.
     *
     * @param dto         Dados do novo modelo
     * @param currentUser Usuário docente ou administrador criador
     * @return Modelo cadastrado
     */
    @Transactional
    public ClinicalCaseTemplateResponseDTO createTemplate(ClinicalCaseTemplateCreateDTO dto, User currentUser) {
        ClinicalCaseTemplate template = templateMapper.toEntity(dto, currentUser);
        template.setExpectedTriggers(concordanceCalculator.normalizeExpectedTriggers(dto.getExpectedTriggers()));

        ClinicalCaseTemplate saved = repository.save(template);
        log.info("Modelo de caso clínico criado com sucesso: id={}, title='{}', user='{}'",
                saved.getId(), saved.getTitle(), currentUser.getEmail());
        return toAuthorizedDTO(saved, currentUser);
    }

    /**
     * Atualiza um modelo de caso clínico existente.
     *
     * @param id          Identificador do modelo
     * @param dto         Novos dados
     * @param currentUser Usuário realizando a atualização
     * @return Modelo atualizado
     */
    @Transactional
    public ClinicalCaseTemplateResponseDTO updateTemplate(UUID id, ClinicalCaseTemplateUpdateDTO dto, User currentUser) {
        ClinicalCaseTemplate template = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Modelo de caso clínico não encontrado: " + id));

        if (template.isSystemTemplate() && currentUser.getRole() != UserRole.ADMIN) {
            throw new BusinessException("Apenas administradores podem modificar modelos canônicos do sistema.");
        }

        templateMapper.updateEntityFromDTO(dto, template);
        template.setExpectedTriggers(concordanceCalculator.normalizeExpectedTriggers(dto.getExpectedTriggers()));

        ClinicalCaseTemplate updated = repository.save(template);
        log.info("Modelo de caso clínico atualizado: id={}, title='{}'", updated.getId(), updated.getTitle());
        return toAuthorizedDTO(updated, currentUser);
    }

    /**
     * Remove um modelo de caso clínico existente.
     *
     * @param id          Identificador do modelo
     * @param currentUser Usuário realizando a exclusão
     */
    @Transactional
    public void deleteTemplate(UUID id, User currentUser) {
        ClinicalCaseTemplate template = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Modelo de caso clínico não encontrado: " + id));

        if (template.isSystemTemplate() && currentUser.getRole() != UserRole.ADMIN) {
            throw new BusinessException("Apenas administradores podem excluir modelos canônicos do sistema.");
        }

        repository.delete(template);
        log.info("Modelo de caso clínico excluído com sucesso: id={}", id);
    }

    private ClinicalCaseTemplateResponseDTO toAuthorizedDTO(ClinicalCaseTemplate template, User currentUser) {
        ClinicalCaseTemplateResponseDTO dto = templateMapper.toResponseDTO(template);
        boolean canViewGoldStandard = currentUser != null
                && (currentUser.getRole() == UserRole.ADMIN || currentUser.getRole() == UserRole.PROFESSOR);
        if (!canViewGoldStandard) {
            dto.setExpectedTriggers(null);
            dto.setPrimaryTriggerCode(null);
            dto.setExpectedSeverity(null);
        }
        return dto;
    }
}
