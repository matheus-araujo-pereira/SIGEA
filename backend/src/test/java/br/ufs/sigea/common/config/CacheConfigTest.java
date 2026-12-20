package br.ufs.sigea.common.config;

import br.ufs.sigea.auth.service.AuthUserCacheService;
import br.ufs.sigea.gtt.module.domain.GttModule;
import br.ufs.sigea.gtt.module.dto.GttModuleCreateDTO;
import br.ufs.sigea.gtt.module.dto.GttModuleStatusUpdateDTO;
import br.ufs.sigea.gtt.module.dto.GttModuleUpdateDTO;
import br.ufs.sigea.gtt.module.mapper.GttModuleMapper;
import br.ufs.sigea.gtt.module.repository.GttModuleRepository;
import br.ufs.sigea.gtt.module.service.GttModuleService;
import br.ufs.sigea.gtt.severity.domain.HarmSeverity;
import br.ufs.sigea.gtt.severity.dto.HarmSeverityCreateDTO;
import br.ufs.sigea.gtt.severity.dto.HarmSeverityStatusUpdateDTO;
import br.ufs.sigea.gtt.severity.dto.HarmSeverityUpdateDTO;
import br.ufs.sigea.gtt.severity.mapper.HarmSeverityMapper;
import br.ufs.sigea.gtt.severity.repository.HarmSeverityRepository;
import br.ufs.sigea.gtt.severity.service.HarmSeverityService;
import br.ufs.sigea.gtt.trigger.domain.GttTrigger;
import br.ufs.sigea.gtt.trigger.dto.GttTriggerCreateDTO;
import br.ufs.sigea.gtt.trigger.dto.GttTriggerStatusUpdateDTO;
import br.ufs.sigea.gtt.trigger.dto.GttTriggerUpdateDTO;
import br.ufs.sigea.gtt.trigger.mapper.GttTriggerMapper;
import br.ufs.sigea.gtt.trigger.repository.GttTriggerRepository;
import br.ufs.sigea.gtt.trigger.service.GttTriggerService;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.domain.UserRole;
import br.ufs.sigea.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CacheConfigTest {

    @Configuration
    @Import(CacheConfig.class)
    static class TestCachingContext {

        @Bean
        UserRepository userRepository() {
            return mock(UserRepository.class);
        }

        @Bean
        GttModuleRepository gttModuleRepository() {
            return mock(GttModuleRepository.class);
        }

        @Bean
        GttTriggerRepository gttTriggerRepository() {
            return mock(GttTriggerRepository.class);
        }

        @Bean
        HarmSeverityRepository harmSeverityRepository() {
            return mock(HarmSeverityRepository.class);
        }

        @Bean
        GttModuleMapper gttModuleMapper() {
            return Mappers.getMapper(GttModuleMapper.class);
        }

        @Bean
        GttTriggerMapper gttTriggerMapper() {
            return Mappers.getMapper(GttTriggerMapper.class);
        }

        @Bean
        HarmSeverityMapper harmSeverityMapper() {
            return Mappers.getMapper(HarmSeverityMapper.class);
        }

        @Bean
        AuthUserCacheService authUserCacheService(UserRepository userRepository) {
            return new AuthUserCacheService(userRepository);
        }

        @Bean
        GttModuleService gttModuleService(
                GttModuleRepository moduleRepository,
                GttTriggerRepository triggerRepository,
                GttModuleMapper moduleMapper
        ) {
            return new GttModuleService(moduleRepository, triggerRepository, moduleMapper);
        }

        @Bean
        GttTriggerService gttTriggerService(
                GttTriggerRepository triggerRepository,
                GttModuleRepository moduleRepository,
                GttTriggerMapper triggerMapper
        ) {
            return new GttTriggerService(triggerRepository, moduleRepository, triggerMapper);
        }

        @Bean
        HarmSeverityService harmSeverityService(
                HarmSeverityRepository severityRepository,
                HarmSeverityMapper severityMapper
        ) {
            return new HarmSeverityService(severityRepository, severityMapper);
        }
    }

    @Test
    @DisplayName("Deve registrar todas as regiões de cache Caffeine e operar cache/evicção via proxy Spring")
    void shouldConfigureCaffeineCachesAndProxyCachingAndEviction() {
        try (AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext(TestCachingContext.class)) {
            CacheManager cacheManager = ctx.getBean(CacheManager.class);
            assertThat(cacheManager.getCacheNames()).containsExactlyInAnyOrder(
                    CacheConfig.GTT_MODULES_CATALOG,
                    CacheConfig.GTT_TRIGGERS_CATALOG,
                    CacheConfig.HARM_SEVERITIES_GUIDE,
                    CacheConfig.AUTH_USER_BY_EMAIL
            );

            // 1. AuthUserCacheService: normalização de chave, cache hit, não cacheia vazio e evicção imediata
            UserRepository userRepo = ctx.getBean(UserRepository.class);
            AuthUserCacheService authCache = ctx.getBean(AuthUserCacheService.class);

            User user = User.builder()
                    .id(UUID.randomUUID())
                    .email("admin@academico.ufs.br")
                    .fullName("Admin UFS")
                    .role(UserRole.ADMIN)
                    .isActive(true)
                    .build();
            when(userRepo.findByEmailIgnoreCase("admin@academico.ufs.br")).thenReturn(Optional.of(user));
            when(userRepo.findByEmailIgnoreCase("ausente@academico.ufs.br")).thenReturn(Optional.empty());

            assertThat(authCache.findByEmail("admin@academico.ufs.br")).contains(user);
            assertThat(authCache.findByEmail("  ADMIN@ACADEMICO.UFS.BR ")).contains(user);
            verify(userRepo, times(1)).findByEmailIgnoreCase("admin@academico.ufs.br");

            authCache.evictByEmail("  ADMIN@academico.ufs.br ");
            assertThat(authCache.findByEmail("admin@academico.ufs.br")).contains(user);
            verify(userRepo, times(2)).findByEmailIgnoreCase("admin@academico.ufs.br");

            // Optional.empty() não é armazenado em cache (unless = "#result == null")
            assertThat(authCache.findByEmail("ausente@academico.ufs.br")).isEmpty();
            assertThat(authCache.findByEmail("ausente@academico.ufs.br")).isEmpty();
            verify(userRepo, times(2)).findByEmailIgnoreCase("ausente@academico.ufs.br");

            // 2. GttModuleService: cache e evicção nas 4 mutações
            GttModuleRepository moduleRepo = ctx.getBean(GttModuleRepository.class);
            GttTriggerRepository triggerRepo = ctx.getBean(GttTriggerRepository.class);
            GttModuleService moduleService = ctx.getBean(GttModuleService.class);

            UUID moduleId = UUID.randomUUID();
            GttModule module = GttModule.builder()
                    .id(moduleId).code("C").name("Cuidados").description("Desc").isActive(true).build();
            when(moduleRepo.findAllByIsActiveTrueOrderByNameAscCodeAsc()).thenReturn(List.of(module));
            when(triggerRepo.countByModuleId(moduleId)).thenReturn(15L);
            when(moduleRepo.existsByCodeIgnoreCase("X")).thenReturn(false);
            when(moduleRepo.save(any(GttModule.class))).thenReturn(module);
            when(moduleRepo.findById(moduleId)).thenReturn(Optional.of(module));
            when(moduleRepo.existsByCodeIgnoreCaseAndIdNot("C", moduleId)).thenReturn(false);
            when(triggerRepo.existsByModuleId(moduleId)).thenReturn(false);

            moduleService.getCatalog();
            moduleService.getCatalog();
            verify(moduleRepo, times(1)).findAllByIsActiveTrueOrderByNameAscCodeAsc();

            moduleService.createModule(GttModuleCreateDTO.builder().code("X").name("Extra").build());
            moduleService.getCatalog();
            verify(moduleRepo, times(2)).findAllByIsActiveTrueOrderByNameAscCodeAsc();

            moduleService.updateModule(moduleId, GttModuleUpdateDTO.builder().code("C").name("Cuidados 2").build());
            moduleService.getCatalog();
            verify(moduleRepo, times(3)).findAllByIsActiveTrueOrderByNameAscCodeAsc();

            moduleService.updateStatus(moduleId, GttModuleStatusUpdateDTO.builder().isActive(false).build());
            moduleService.getCatalog();
            verify(moduleRepo, times(4)).findAllByIsActiveTrueOrderByNameAscCodeAsc();

            moduleService.deleteModule(moduleId);
            moduleService.getCatalog();
            verify(moduleRepo, times(5)).findAllByIsActiveTrueOrderByNameAscCodeAsc();

            // 3. GttTriggerService: cache (geral e por módulo) e evicção nas 4 mutações
            GttTriggerService triggerService = ctx.getBean(GttTriggerService.class);
            UUID triggerId = UUID.randomUUID();
            GttTrigger trigger = GttTrigger.builder()
                    .id(triggerId).module(module).code("C1").name("Transfusão").description("Desc").isActive(true).build();
            when(triggerRepo.findAllActiveWithModule()).thenReturn(List.of(trigger));
            when(triggerRepo.findAllByModuleIdAndIsActiveTrue(moduleId)).thenReturn(List.of(trigger));
            when(triggerRepo.existsByCodeIgnoreCase("C99")).thenReturn(false);
            when(triggerRepo.save(any(GttTrigger.class))).thenReturn(trigger);
            when(triggerRepo.findByIdWithModule(triggerId)).thenReturn(Optional.of(trigger));
            when(triggerRepo.existsByCodeIgnoreCaseAndIdNot("C1", triggerId)).thenReturn(false);
            when(triggerRepo.findById(triggerId)).thenReturn(Optional.of(trigger));

            triggerService.getCatalog(null);
            triggerService.getCatalog(null);
            triggerService.getCatalog(moduleId);
            triggerService.getCatalog(moduleId);
            verify(triggerRepo, times(1)).findAllActiveWithModule();
            verify(triggerRepo, times(1)).findAllByModuleIdAndIsActiveTrue(moduleId);

            triggerService.createTrigger(GttTriggerCreateDTO.builder()
                    .moduleId(moduleId).code("C99").name("Novo").description("Desc").build());
            triggerService.getCatalog(null);
            triggerService.getCatalog(moduleId);
            verify(triggerRepo, times(2)).findAllActiveWithModule();
            verify(triggerRepo, times(2)).findAllByModuleIdAndIsActiveTrue(moduleId);

            triggerService.updateTrigger(triggerId, GttTriggerUpdateDTO.builder()
                    .moduleId(moduleId).code("C1").name("Editado").description("Desc").build());
            triggerService.getCatalog(null);
            verify(triggerRepo, times(3)).findAllActiveWithModule();

            triggerService.updateStatus(triggerId, GttTriggerStatusUpdateDTO.builder().isActive(false).build());
            triggerService.getCatalog(null);
            verify(triggerRepo, times(4)).findAllActiveWithModule();

            triggerService.deleteTrigger(triggerId);
            triggerService.getCatalog(null);
            verify(triggerRepo, times(5)).findAllActiveWithModule();

            // 4. HarmSeverityService: cache e evicção nas 4 mutações
            HarmSeverityRepository severityRepo = ctx.getBean(HarmSeverityRepository.class);
            HarmSeverityService severityService = ctx.getBean(HarmSeverityService.class);
            UUID sevId = UUID.randomUUID();
            HarmSeverity severity = HarmSeverity.builder()
                    .id(sevId).categoryLetter("E").name("Temporário").description("Desc").isHarm(true).isActive(true).build();
            when(severityRepo.findAllByIsActiveTrueOrderByCategoryLetterAsc()).thenReturn(List.of(severity));
            when(severityRepo.existsByCategoryLetterIgnoreCase("Z")).thenReturn(false);
            when(severityRepo.save(any(HarmSeverity.class))).thenReturn(severity);
            when(severityRepo.findById(sevId)).thenReturn(Optional.of(severity));
            when(severityRepo.existsByCategoryLetterIgnoreCaseAndIdNot("E", sevId)).thenReturn(false);

            severityService.getGuide();
            severityService.getGuide();
            verify(severityRepo, times(1)).findAllByIsActiveTrueOrderByCategoryLetterAsc();

            severityService.createSeverity(HarmSeverityCreateDTO.builder()
                    .categoryLetter("Z").name("Teste").description("Desc").isHarm(false).build());
            severityService.getGuide();
            verify(severityRepo, times(2)).findAllByIsActiveTrueOrderByCategoryLetterAsc();

            severityService.updateSeverity(sevId, HarmSeverityUpdateDTO.builder()
                    .categoryLetter("E").name("Editado").description("Desc").isHarm(true).build());
            severityService.getGuide();
            verify(severityRepo, times(3)).findAllByIsActiveTrueOrderByCategoryLetterAsc();

            severityService.updateStatus(sevId, HarmSeverityStatusUpdateDTO.builder().isActive(false).build());
            severityService.getGuide();
            verify(severityRepo, times(4)).findAllByIsActiveTrueOrderByCategoryLetterAsc();

            severityService.deleteSeverity(sevId);
            severityService.getGuide();
            verify(severityRepo, times(5)).findAllByIsActiveTrueOrderByCategoryLetterAsc();
        }
    }
}
