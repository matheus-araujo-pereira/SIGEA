package br.ufs.sigea.academic.activity.service;

import br.ufs.sigea.academic.activity.domain.data.ExpectedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.dto.DiagnosticConcordanceDTO;
import br.ufs.sigea.academic.activity.dto.TriggerConcordanceItemDTO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Calculadora clínica responsável por confrontar os gatilhos IHI-GTT submetidos pelo discente
 * com o Gabarito Padrão-Ouro configurado pelo docente, produzindo indicadores de concordância
 * (Verdadeiros Positivos, Falsos Positivos, Falsos Negativos, Precisão, Sensibilidade, F1-Score
 * e concordância na gravidade NCC MERP).
 */
@Component
public class DiagnosticConcordanceCalculator {

    /**
     * Normaliza a lista opcional de gatilhos esperados para persistência limpa em JSONB.
     *
     * @param triggers Lista bruta recebida na criação ou atualização
     * @return Lista normalizada ou {@code null} quando vazia/ausente
     */
    public List<ExpectedTriggerData> normalizeExpectedTriggers(List<ExpectedTriggerData> triggers) {
        if (triggers == null || triggers.isEmpty()) {
            return null;
        }
        Map<String, ExpectedTriggerData> normalizedMap = new LinkedHashMap<>();
        for (ExpectedTriggerData item : triggers) {
            if (item == null) {
                continue;
            }
            String triggerCode = normalizeUpper(item.getTriggerCode());
            if (triggerCode == null) {
                continue;
            }
            String severityCode = normalizeUpper(item.getExpectedSeverityCode());
            String rationale = trimToNull(item.getClinicalRationale());
            normalizedMap.putIfAbsent(triggerCode, ExpectedTriggerData.builder()
                    .triggerCode(triggerCode)
                    .expectedSeverityCode(severityCode)
                    .clinicalRationale(rationale)
                    .build());
        }
        return normalizedMap.isEmpty() ? null : new ArrayList<>(normalizedMap.values());
    }

    /**
     * Calcula as métricas de concordância diagnóstica quando a atividade possui gabarito padrão-ouro.
     *
     * @param expectedTriggers  Gabarito padrão-ouro da atividade (nulo ou vazio quando não configurado)
     * @param submittedTriggers Gatilhos submetidos pelo discente na resolução
     * @return Objeto consolidado de concordância ou {@code null} se não houver gabarito válido
     */
    public DiagnosticConcordanceDTO calculate(
            List<ExpectedTriggerData> expectedTriggers,
            List<IdentifiedTriggerData> submittedTriggers
    ) {
        if (expectedTriggers == null || expectedTriggers.isEmpty()) {
            return null;
        }

        Map<String, ExpectedTriggerData> expectedMap = new LinkedHashMap<>();
        for (ExpectedTriggerData expected : expectedTriggers) {
            String code = expected != null ? normalizeUpper(expected.getTriggerCode()) : null;
            if (code != null) {
                expectedMap.putIfAbsent(code, expected);
            }
        }
        if (expectedMap.isEmpty()) {
            return null;
        }

        Map<String, IdentifiedTriggerData> submittedMap = new LinkedHashMap<>();
        if (submittedTriggers != null) {
            for (IdentifiedTriggerData submitted : submittedTriggers) {
                String code = submitted != null ? normalizeUpper(submitted.getTriggerCode()) : null;
                if (code != null) {
                    submittedMap.putIfAbsent(code, submitted);
                }
            }
        }

        List<TriggerConcordanceItemDTO> truePositives = new ArrayList<>();
        List<TriggerConcordanceItemDTO> falseNegatives = new ArrayList<>();
        List<TriggerConcordanceItemDTO> falsePositives = new ArrayList<>();
        int severityMatchCount = 0;

        for (Map.Entry<String, ExpectedTriggerData> entry : expectedMap.entrySet()) {
            String code = entry.getKey();
            ExpectedTriggerData expected = entry.getValue();
            String expectedSeverity = normalizeUpper(expected.getExpectedSeverityCode());
            String rationale = trimToNull(expected.getClinicalRationale());

            IdentifiedTriggerData submitted = submittedMap.get(code);
            if (submitted != null) {
                String submittedSeverity = normalizeUpper(submitted.getHarmSeverityLetter());
                boolean severityMatched = expectedSeverity != null && expectedSeverity.equals(submittedSeverity);
                if (severityMatched) {
                    severityMatchCount++;
                }
                truePositives.add(TriggerConcordanceItemDTO.builder()
                        .triggerCode(code)
                        .expectedSeverityCode(expectedSeverity)
                        .submittedSeverityCode(submittedSeverity)
                        .severityMatched(severityMatched)
                        .clinicalRationale(rationale)
                        .build());
            } else {
                falseNegatives.add(TriggerConcordanceItemDTO.builder()
                        .triggerCode(code)
                        .expectedSeverityCode(expectedSeverity)
                        .submittedSeverityCode(null)
                        .severityMatched(false)
                        .clinicalRationale(rationale)
                        .build());
            }
        }

        for (Map.Entry<String, IdentifiedTriggerData> entry : submittedMap.entrySet()) {
            String code = entry.getKey();
            if (!expectedMap.containsKey(code)) {
                falsePositives.add(TriggerConcordanceItemDTO.builder()
                        .triggerCode(code)
                        .expectedSeverityCode(null)
                        .submittedSeverityCode(normalizeUpper(entry.getValue().getHarmSeverityLetter()))
                        .severityMatched(false)
                        .clinicalRationale(null)
                        .build());
            }
        }

        int tp = truePositives.size();
        int fp = falsePositives.size();
        int fn = falseNegatives.size();

        double precision = (tp + fp) > 0 ? roundTwoDecimals((tp * 100.0) / (tp + fp)) : 0.0;
        double recall = roundTwoDecimals((tp * 100.0) / (tp + fn));
        double f1Score = (precision + recall) > 0.0
                ? roundTwoDecimals((2.0 * precision * recall) / (precision + recall))
                : 0.0;
        double severityConcordance = tp > 0 ? roundTwoDecimals((severityMatchCount * 100.0) / tp) : 0.0;

        return DiagnosticConcordanceDTO.builder()
                .expectedCount(expectedMap.size())
                .submittedCount(submittedMap.size())
                .truePositiveCount(tp)
                .falsePositiveCount(fp)
                .falseNegativeCount(fn)
                .severityMatchCount(severityMatchCount)
                .severityConcordancePercent(severityConcordance)
                .precisionPercent(precision)
                .recallPercent(recall)
                .f1ScorePercent(f1Score)
                .truePositives(truePositives)
                .falsePositives(falsePositives)
                .falseNegatives(falseNegatives)
                .build();
    }

    private String normalizeUpper(String raw) {
        String trimmed = trimToNull(raw);
        return trimmed != null ? trimmed.toUpperCase(Locale.ROOT) : null;
    }

    private String trimToNull(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
