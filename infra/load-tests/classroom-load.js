import http from 'k6/http';
import { check, group, sleep } from 'k6';
import { Counter, Rate, Trend } from 'k6/metrics';

/**
 * Teste de Carga SIGEA — Simulação de Aula Prática (IHI-GTT)
 *
 * Cenários simultâneos:
 *  1. students_classroom: 30 discentes (ramp-up -> platô -> ramp-down) autenticando,
 *     consultando catálogos GTT autorizados para STUDENT, listando turmas/atividades,
 *     salvando rascunhos com controle de versão otimista (tratando HTTP 409 como esperado)
 *     e consultando suas próprias submissões.
 *  2. professor_dashboard: 1 docente consultando periodicamente o dashboard epidemiológico da turma.
 *
 * ZERO segredos hardcoded: todas as credenciais e URLs vêm de variáveis de ambiente (__ENV).
 */

const BASE_URL = (__ENV.BASE_URL || 'http://localhost:8080').replace(/\/+$/, '');
const STUDENT_EMAIL = __ENV.STUDENT_EMAIL || '';
const STUDENT_PASSWORD = __ENV.STUDENT_PASSWORD || '';
const PROFESSOR_EMAIL = __ENV.PROFESSOR_EMAIL || '';
const PROFESSOR_PASSWORD = __ENV.PROFESSOR_PASSWORD || '';
const CONFIGURED_CLASS_ID = __ENV.CLASS_ID || '';
const CONFIGURED_ACTIVITY_ID = __ENV.ACTIVITY_ID || '';

const MAX_STUDENTS = Number(__ENV.MAX_STUDENTS || 30);
const RAMP_UP = __ENV.RAMP_UP || '30s';
const PLATEAU = __ENV.PLATEAU || '2m';
const RAMP_DOWN = __ENV.RAMP_DOWN || '30s';
const PROFESSOR_DURATION = __ENV.PROFESSOR_DURATION || '3m';

const draftSaveDuration = new Trend('sigea_draft_save_duration', true);
const dashboardDuration = new Trend('sigea_dashboard_duration', true);
const draftVersionConflicts = new Counter('sigea_draft_version_conflicts');
const businessChecksRate = new Rate('sigea_business_checks_passed');

const draftExpectedStatuses = http.expectedStatuses(200, 409);

export const options = {
  scenarios: {
    students_classroom: {
      executor: 'ramping-vus',
      exec: 'studentClassroomFlow',
      startVUs: 1,
      stages: [
        { duration: RAMP_UP, target: MAX_STUDENTS },
        { duration: PLATEAU, target: MAX_STUDENTS },
        { duration: RAMP_DOWN, target: 0 },
      ],
      gracefulRampDown: '15s',
    },
    professor_dashboard: {
      executor: 'constant-vus',
      exec: 'professorDashboardFlow',
      vus: 1,
      duration: PROFESSOR_DURATION,
    },
  },
  thresholds: {
    http_req_duration: ['p(95)<1500', 'p(99)<3000'],
    http_req_failed: ['rate<0.01'],
    sigea_draft_save_duration: ['p(95)<1200', 'p(99)<2500'],
    sigea_dashboard_duration: ['p(95)<1500', 'p(99)<3000'],
    sigea_business_checks_passed: ['rate>0.99'],
  },
};

// Estado local por VU (evita re-login desnecessário em cada iteração)
let vuStudentToken = null;
let vuStudentClassId = CONFIGURED_CLASS_ID;
let vuStudentActivityId = CONFIGURED_ACTIVITY_ID;
let vuDraftVersion = null;

let vuProfessorToken = null;
let vuProfessorClassId = CONFIGURED_CLASS_ID;

export function setup() {
  if (!STUDENT_EMAIL || !STUDENT_PASSWORD) {
    throw new Error(
      'Variáveis obrigatórias ausentes: defina STUDENT_EMAIL e STUDENT_PASSWORD via -e ou ambiente.'
    );
  }
  if (!PROFESSOR_EMAIL || !PROFESSOR_PASSWORD) {
    throw new Error(
      'Variáveis obrigatórias ausentes: defina PROFESSOR_EMAIL e PROFESSOR_PASSWORD via -e ou ambiente.'
    );
  }
  return { baseUrl: BASE_URL };
}

function authHeaders(token) {
  return {
    Authorization: `Bearer ${token}`,
    'Content-Type': 'application/json',
    Accept: 'application/json',
  };
}

function login(email, password, tag) {
  const res = http.post(
    `${BASE_URL}/api/auth/login`,
    JSON.stringify({ email, password }),
    {
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      tags: { endpoint: 'auth_login', role: tag },
    }
  );

  const ok = check(res, {
    [`[${tag}] login retornou 200`]: (r) => r.status === 200,
    [`[${tag}] token JWT presente`]: (r) => Boolean(r.json('data.token')),
  });
  businessChecksRate.add(ok);

  if (res.status !== 200) {
    return null;
  }
  return res.json('data.token');
}

function buildDraftPayload(version) {
  const payload = {
    identifiedTriggers: [
      {
        triggerCode: 'M5',
        triggerName: 'Elevação de ureia ou creatinina sérica',
        moduleCode: 'M',
        isHarm: true,
        harmSeverityLetter: 'F',
        clinicalJustification: `Rascunho k6 VU=${__VU} iter=${__ITER} — evidência simulada de nefrotoxicidade.`,
      },
    ],
    qualityToolsData: {
      ishikawa: {
        centralProblem: 'Monitoramento tardio de função renal',
        methodCauses: ['Ausência de alerta automático de creatinina'],
        machineCauses: [],
        measurementCauses: [],
        environmentCauses: [],
        manpowerCauses: [],
        materialCauses: [],
      },
      gutItems: [
        {
          problem: 'Atraso no ajuste de dose renal',
          gravity: 5,
          urgency: 4,
          trend: 4,
        },
      ],
      fiveWTwoHItems: [],
      pdca: { plan: '', doPhase: '', checkPhase: '', actPhase: '' },
      swot: { strengths: [], weaknesses: [], opportunities: [], threats: [] },
      brainstormingNotes: ['Checklist beira-leito para drogas nefrotóxicas'],
    },
    isDraft: true,
  };

  if (version !== null && version !== undefined) {
    payload.version = version;
  }
  return payload;
}

export function studentClassroomFlow() {
  // 1. Autenticação na primeira iteração do VU
  if (!vuStudentToken) {
    group('student_login', () => {
      vuStudentToken = login(STUDENT_EMAIL, STUDENT_PASSWORD, 'STUDENT');
    });
    if (!vuStudentToken) {
      sleep(2);
      return;
    }
  }

  const headers = authHeaders(vuStudentToken);

  // 2. Consulta aos catálogos GTT autorizados para STUDENT
  group('student_gtt_catalogs', () => {
    const responses = http.batch([
      ['GET', `${BASE_URL}/api/gtt/modules/catalog`, null, { headers, tags: { endpoint: 'gtt_modules_catalog' } }],
      ['GET', `${BASE_URL}/api/gtt/triggers/catalog`, null, { headers, tags: { endpoint: 'gtt_triggers_catalog' } }],
      ['GET', `${BASE_URL}/api/gtt/severities/guide`, null, { headers, tags: { endpoint: 'gtt_severities_guide' } }],
    ]);

    const ok = check(responses, {
      '[STUDENT] GET /api/gtt/modules/catalog 200': (r) => r[0].status === 200,
      '[STUDENT] GET /api/gtt/triggers/catalog 200': (r) => r[1].status === 200,
      '[STUDENT] GET /api/gtt/severities/guide 200': (r) => r[2].status === 200,
    });
    businessChecksRate.add(ok);
  });

  sleep(0.5);

  // 3. Consulta às turmas e atividades matriculadas
  group('student_classes_and_activities', () => {
    const classesRes = http.get(`${BASE_URL}/api/academic/classes/my-classes`, {
      headers,
      tags: { endpoint: 'student_my_classes' },
    });
    const classesOk = check(classesRes, {
      '[STUDENT] GET /api/academic/classes/my-classes 200': (r) => r.status === 200,
    });
    businessChecksRate.add(classesOk);

    if (!vuStudentClassId && classesRes.status === 200) {
      const content = classesRes.json('data.content');
      if (Array.isArray(content) && content.length > 0) {
        vuStudentClassId = content[0].id;
      }
    }

    if (vuStudentClassId) {
      const actsRes = http.get(
        `${BASE_URL}/api/academic/activities?classId=${vuStudentClassId}`,
        { headers, tags: { endpoint: 'student_class_activities' } }
      );
      const actsOk = check(actsRes, {
        '[STUDENT] GET /api/academic/activities?classId 200': (r) => r.status === 200,
      });
      businessChecksRate.add(actsOk);

      if (!vuStudentActivityId && actsRes.status === 200) {
        const activities = actsRes.json('data.content') || actsRes.json('data');
        if (Array.isArray(activities) && activities.length > 0) {
          vuStudentActivityId = activities[0].id;
        }
      }
    }
  });

  // 4. Leitura da atividade + salvamento automático de rascunho com version (409 esperado)
  if (vuStudentActivityId) {
    group('student_draft_autosave', () => {
      const detailRes = http.get(
        `${BASE_URL}/api/academic/activities/${vuStudentActivityId}`,
        { headers, tags: { endpoint: 'student_activity_detail' } }
      );
      const detailOk = check(detailRes, {
        '[STUDENT] GET /api/academic/activities/{id} 200': (r) => r.status === 200,
      });
      businessChecksRate.add(detailOk);

      if (detailRes.status === 200) {
        const sub = detailRes.json('data.studentSubmission');
        if (sub && sub.isDraft === false) {
          // Atividade já submetida definitivamente; não tenta sobrescrever
          return;
        }
        if (sub && sub.version !== undefined && sub.version !== null) {
          vuDraftVersion = sub.version;
        }
      }

      const saveRes = http.post(
        `${BASE_URL}/api/academic/activities/${vuStudentActivityId}/submissions`,
        JSON.stringify(buildDraftPayload(vuDraftVersion)),
        {
          headers,
          responseCallback: draftExpectedStatuses,
          tags: { endpoint: 'student_save_draft' },
        }
      );

      draftSaveDuration.add(saveRes.timings.duration);

      if (saveRes.status === 409) {
        draftVersionConflicts.add(1);
        vuDraftVersion = null;
      } else if (saveRes.status === 200) {
        const newVersion = saveRes.json('data.version');
        if (newVersion !== undefined && newVersion !== null) {
          vuDraftVersion = newVersion;
        }
      }

      const saveOk = check(saveRes, {
        '[STUDENT] POST draft retornou 200 ou 409 (conflito otimista esperado)': (r) =>
          r.status === 200 || r.status === 409,
      });
      businessChecksRate.add(saveOk);
    });
  }

  // 5. Consulta às próprias submissões
  group('student_my_submissions', () => {
    const subsRes = http.get(`${BASE_URL}/api/academic/submissions/my-submissions`, {
      headers,
      tags: { endpoint: 'student_my_submissions' },
    });
    const subsOk = check(subsRes, {
      '[STUDENT] GET /api/academic/submissions/my-submissions 200': (r) => r.status === 200,
    });
    businessChecksRate.add(subsOk);
  });

  sleep(1 + Math.random() * 2);
}

export function professorDashboardFlow() {
  if (!vuProfessorToken) {
    group('professor_login', () => {
      vuProfessorToken = login(PROFESSOR_EMAIL, PROFESSOR_PASSWORD, 'PROFESSOR');
    });
    if (!vuProfessorToken) {
      sleep(3);
      return;
    }
  }

  const headers = authHeaders(vuProfessorToken);

  if (!vuProfessorClassId) {
    const classesRes = http.get(`${BASE_URL}/api/academic/classes/my-classes`, {
      headers,
      tags: { endpoint: 'professor_my_classes' },
    });
    if (classesRes.status === 200) {
      const content = classesRes.json('data.content');
      if (Array.isArray(content) && content.length > 0) {
        vuProfessorClassId = content[0].id;
      }
    }
  }

  if (vuProfessorClassId) {
    group('professor_class_dashboard', () => {
      const dashRes = http.get(
        `${BASE_URL}/api/academic/classes/${vuProfessorClassId}/dashboard`,
        { headers, tags: { endpoint: 'professor_class_dashboard' } }
      );
      dashboardDuration.add(dashRes.timings.duration);

      const dashOk = check(dashRes, {
        '[PROFESSOR] GET /api/academic/classes/{id}/dashboard 200': (r) => r.status === 200,
      });
      businessChecksRate.add(dashOk);
    });
  }

  sleep(5);
}
