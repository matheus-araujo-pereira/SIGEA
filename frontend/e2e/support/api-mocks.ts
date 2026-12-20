import { Page } from '@playwright/test';

export interface MockUser {
  id: string;
  fullName: string;
  email: string;
  role: 'ADMIN' | 'PROFESSOR' | 'STUDENT';
  registrationNumber: string | null;
  mustChangePassword: boolean;
  isActive: boolean;
}

export const STUDENT_USER: MockUser = {
  id: '11111111-1111-4111-8111-111111111111',
  fullName: 'Matheus Araujo Pereira',
  email: 'matheus.e2e@academico.ufs.br',
  role: 'STUDENT',
  registrationNumber: '202100114080',
  mustChangePassword: false,
  isActive: true,
};

export const PROFESSOR_USER: MockUser = {
  id: '22222222-2222-4222-8222-222222222222',
  fullName: 'Profª. Drª. Ana Waleska',
  email: 'anawaleska.e2e@academico.ufs.br',
  role: 'PROFESSOR',
  registrationNumber: null,
  mustChangePassword: false,
  isActive: true,
};

export const ADMIN_USER: MockUser = {
  id: '33333333-3333-4333-8333-333333333333',
  fullName: 'Administrador SIGEA UFS',
  email: 'admin.e2e@academico.ufs.br',
  role: 'ADMIN',
  registrationNumber: null,
  mustChangePassword: false,
  isActive: true,
};

export function createValidFakeJwt(user: MockUser): string {
  const header = Buffer.from(JSON.stringify({ alg: 'HS256', typ: 'JWT' })).toString('base64url');
  const payload = Buffer.from(
    JSON.stringify({
      sub: user.email,
      role: user.role,
      exp: Math.floor(Date.now() / 1000) + 3600,
    })
  ).toString('base64url');
  return `${header}.${payload}.e2e-signature`;
}

export async function seedAuthSession(page: Page, user: MockUser): Promise<void> {
  const token = createValidFakeJwt(user);
  await page.addInitScript(
    ({ jwt, storedUser }) => {
      window.localStorage.setItem('sigea_token', jwt);
      window.localStorage.setItem('sigea_user', JSON.stringify(storedUser));
    },
    { jwt: token, storedUser: user }
  );
}

export const MOCK_GTT_MODULES = [
  {
    id: 'mod-c',
    code: 'C',
    name: 'Módulo de Cuidados Gerais (Care)',
    description: 'Gatilhos de cuidado clínico geral em internação.',
    isActive: true,
  },
  {
    id: 'mod-m',
    code: 'M',
    name: 'Módulo de Medicamentos (Medication)',
    description: 'Gatilhos relacionados a terapia medicamentosa.',
    isActive: true,
  },
  {
    id: 'mod-s',
    code: 'S',
    name: 'Módulo Cirúrgico (Surgical)',
    description: 'Gatilhos perioperatórios e cirúrgicos.',
    isActive: true,
  },
];

export const MOCK_GTT_TRIGGERS = [
  {
    id: 'trig-m5',
    code: 'M5',
    name: 'Elevação de ureia ou creatinina sérica (> 2x basal)',
    description: 'Avaliar nefrotoxicidade medicamentosa.',
    moduleCode: 'M',
    moduleName: 'Módulo de Medicamentos',
    isActive: true,
  },
  {
    id: 'trig-c7',
    code: 'C7',
    name: 'Queda do paciente durante internação',
    description: 'Verificar dano físico decorrente de queda.',
    moduleCode: 'C',
    moduleName: 'Módulo de Cuidados Gerais',
    isActive: true,
  },
  {
    id: 'trig-s1',
    code: 'S1',
    name: 'Retorno ao centro cirúrgico',
    description: 'Reoperação não planejada.',
    moduleCode: 'S',
    moduleName: 'Módulo Cirúrgico',
    isActive: true,
  },
];

export const MOCK_HARM_SEVERITIES = [
  {
    id: 'sev-e',
    categoryLetter: 'E',
    description: 'Dano temporário ao paciente com necessidade de intervenção',
    isHarm: true,
    isActive: true,
  },
  {
    id: 'sev-f',
    categoryLetter: 'F',
    description: 'Dano temporário ao paciente com prolongamento da internação',
    isHarm: true,
    isActive: true,
  },
  {
    id: 'sev-g',
    categoryLetter: 'G',
    description: 'Dano permanente ao paciente',
    isHarm: true,
    isActive: true,
  },
];

export function jsonOk(data: unknown, message = 'OK') {
  return {
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify({ success: true, message, data }),
  };
}
