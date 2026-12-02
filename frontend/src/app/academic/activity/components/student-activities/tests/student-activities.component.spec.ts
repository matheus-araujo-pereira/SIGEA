import { ComponentFixture, TestBed } from '@angular/core/testing';
import { StudentActivitiesComponent } from '../student-activities.component';
import { ActivityService } from '../../../services/activity.service';
import { AcademicClassService } from '../../../../clazz/services/academic-class.service';
import { ToastService } from '../../../../../common/services/toast.service';
import { Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { SubmissionResponseDTO } from '../../../models/activity.model';

describe('StudentActivitiesComponent', () => {
  let component: StudentActivitiesComponent;
  let fixture: ComponentFixture<StudentActivitiesComponent>;
  let activityServiceSpy: jest.Mocked<ActivityService>;
  let toastSpy: jest.Mocked<ToastService>;
  let routerSpy: jest.Mocked<Router>;
  let classServiceSpy: jest.Mocked<AcademicClassService>;

  const mockSubmissions: SubmissionResponseDTO[] = [
    {
      id: 'sub1',
      activityId: 'act1',
      activityTitle: 'Caso Clínico 1',
      studentId: 'st1',
      studentName: 'Matheus Araujo',
      studentEmail: 'matheus@academico.ufs.br',
      submissionDate: '2026-09-10T10:00:00Z',
      isGraded: true,
      grade: 9.5,
      pedagogicalFeedback: 'Excelente raciocínio clínico!',
      identifiedTriggers: [],
      qualityToolsData: {},
    },
    {
      id: 'sub2',
      activityId: 'act2',
      activityTitle: 'Caso Clínico 2',
      studentId: 'st1',
      studentName: 'Matheus Araujo',
      studentEmail: 'matheus@academico.ufs.br',
      submissionDate: '2026-09-12T14:00:00Z',
      isGraded: false,
      grade: null,
      pedagogicalFeedback: null,
      identifiedTriggers: [],
      qualityToolsData: {},
    },
  ];

  beforeEach(async () => {
    activityServiceSpy = {
      getMySubmissions: jest.fn().mockReturnValue(of({
        success: true,
        message: 'OK',
        data: {
          content: mockSubmissions,
          totalElements: 2,
          totalPages: 1,
          size: 10,
          page: 0,
          first: true,
          last: true,
        },
        timestamp: '2026-09-14T00:00:00Z',
      })),
      listActivities: jest.fn().mockReturnValue(of({
        success: true,
        message: 'OK',
        data: {
          content: [
            {
              id: 'act-pending-1',
              title: 'Caso Clínico Pendente',
              description: 'Descrição do caso',
              deadline: '2099-12-31T23:59:59Z',
              isExpired: false,
              submissionCount: 0,
            },
            {
              id: 'act-pending-2',
              title: 'Caso Clínico Pendente 2',
              description: 'Descrição do caso 2',
              deadline: '2099-11-30T23:59:59Z',
              isExpired: false,
              submissionCount: 0,
            },
          ],
          totalElements: 2,
          totalPages: 1,
          size: 20,
          page: 0,
          first: true,
          last: true,
        },
        timestamp: '2026-09-14T00:00:00Z',
      })),
    } as unknown as jest.Mocked<ActivityService>;

    classServiceSpy = {
      getMyClasses: jest.fn().mockReturnValue(of({
        success: true,
        message: 'OK',
        data: {
          content: [
            {
              id: 'class1',
              subjectName: 'Enfermagem UTI',
              classCode: 'T01',
              academicPeriod: '2026.2',
              formattedName: 'Enfermagem UTI - T01 - 2026.2',
              professorId: 'p1',
              professorName: 'Profª. Drª. Ana Waleska de Menezes Seixas Souza',
              professorEmail: 'anawaleska@academico.ufs.br',
              isClosed: false,
              studentCount: 30,
              activityCount: 3,
            },
          ],
          totalElements: 1,
          totalPages: 1,
          size: 10,
          page: 0,
          first: true,
          last: true,
        },
        timestamp: '2026-09-14T00:00:00Z',
      })),
    } as unknown as jest.Mocked<AcademicClassService>;

    toastSpy = {
      success: jest.fn(),
      error: jest.fn(),
      info: jest.fn(),
      warning: jest.fn(),
    } as unknown as jest.Mocked<ToastService>;

    routerSpy = {
      navigate: jest.fn(),
    } as unknown as jest.Mocked<Router>;

    await TestBed.configureTestingModule({
      imports: [StudentActivitiesComponent],
      providers: [
        { provide: ActivityService, useValue: activityServiceSpy },
        { provide: AcademicClassService, useValue: classServiceSpy },
        { provide: ToastService, useValue: toastSpy },
        { provide: Router, useValue: routerSpy },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(StudentActivitiesComponent);
    component = fixture.componentInstance;
  });

  it('should initialize and load submissions', () => {
    component.ngOnInit();
    expect(activityServiceSpy.getMySubmissions).toHaveBeenCalledWith(0, 10);
    expect(component.submissions().length).toBe(2);
    expect(component.totalElements()).toBe(2);
  });

  it('should handle error when loading submissions', () => {
    activityServiceSpy.getMySubmissions.mockReturnValue(throwError(() => new Error('Error')));
    component.loadSubmissions();
    expect(toastSpy.error).toHaveBeenCalledWith('Erro ao carregar atividades do estudante.');
  });

  it('should filter submissions by ALL, GRADED, and PENDING', () => {
    component.submissions.set(mockSubmissions);

    component.setFilter('ALL');
    expect(component.filteredSubmissions().length).toBe(2);

    component.setFilter('GRADED');
    expect(component.filteredSubmissions().length).toBe(1);
    expect(component.filteredSubmissions()[0].id).toBe('sub1');

    component.setFilter('PENDING');
    expect(component.filteredSubmissions().length).toBe(1);
    expect(component.filteredSubmissions()[0].id).toBe('sub2');
  });

  it('should handle page change', () => {
    activityServiceSpy.getMySubmissions.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: {
        content: mockSubmissions,
        totalElements: 2,
        totalPages: 2,
        size: 10,
        page: 1,
        first: false,
        last: true,
      },
      timestamp: '2026-09-14T00:00:00Z',
    } as any));
    component.onPageChange(1);
    expect(component.currentPage()).toBe(1);
    expect(activityServiceSpy.getMySubmissions).toHaveBeenCalledWith(1, 10);
  });

  it('should navigate to my classes', () => {
    component.goToMyClasses();
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/academic/classes/my-classes']);
  });

  it('should navigate to continue resolution', () => {
    component.continueResolution('act2');
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/academic/activities', 'act2', 'resolve']);
  });

  it('should navigate to view feedback', () => {
    component.viewFeedback('sub1');
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/academic/submissions', 'sub1', 'feedback']);
  });

  it('deve definir pendingActivities vazio quando nao houver turmas ativas', () => {
    classServiceSpy.getMyClasses.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: { content: [{ id: 'closed', isClosed: true } as any] },
      timestamp: '2026-09-14T00:00:00Z',
    } as any));

    (component as any).loadPendingActivities();
    expect(component.pendingActivities().length).toBe(0);
  });

  it('deve tratar erro ao carregar atividades de uma turma', () => {
    classServiceSpy.getMyClasses.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: { content: [{ id: 'c1', isClosed: false } as any] },
      timestamp: '2026-09-14T00:00:00Z',
    } as any));
    activityServiceSpy.listActivities.mockReturnValue(throwError(() => new Error('Falha')));

    (component as any).loadPendingActivities();
    expect(component.pendingActivities().length).toBe(0);
  });

  it('deve tratar erro na chamada getMyClasses silenciosamente', () => {
    classServiceSpy.getMyClasses.mockReturnValue(throwError(() => new Error('Erro')));
    (component as any).loadPendingActivities();
    expect(component.pendingActivities().length).toBe(0);
  });

  it('deve manter atividade em pendentes e exibir badge de rascunho quando isDraft for verdadeiro', () => {
    activityServiceSpy.getMySubmissions.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: {
        content: [
          {
            ...mockSubmissions[1],
            activityId: 'act-pending-1',
            activityDeadline: '2099-12-31T23:59:59Z',
            isActivityExpired: false,
            isDraft: true,
          }
        ],
        totalElements: 1,
        totalPages: 1,
        size: 10,
        page: 0,
        first: true,
        last: true,
      },
      timestamp: '2026-09-14T00:00:00Z',
    } as any));

    component.ngOnInit();
    fixture.detectChanges();

    expect(component.pendingActivities().some((a) => a.id === 'act-pending-1')).toBe(true);
    expect(component.openPendingCount()).toBe(2);
    expect((fixture.nativeElement as HTMLElement).textContent).toContain('Rascunho (Em Andamento)');
  });

  it('deve exibir Prazo Expirado e bloquear acesso para atividades e rascunhos expirados', () => {
    activityServiceSpy.getMySubmissions.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: {
        content: [
          {
            ...mockSubmissions[1],
            id: 'sub-exp-draft',
            activityId: 'act-exp',
            activityTitle: 'Atividade Expirada',
            activityDeadline: '2020-01-01T00:00:00Z',
            isActivityExpired: true,
            isDraft: true,
          },
          {
            ...mockSubmissions[1],
            id: 'sub-exp-by-date',
            activityId: 'act-exp-date',
            activityTitle: 'Atividade Expirada Por Data',
            activityDeadline: '2020-01-01T00:00:00Z',
            isActivityExpired: false,
            isDraft: true,
          },
        ],
        totalElements: 2,
        totalPages: 1,
        size: 10,
        page: 0,
        first: true,
        last: true,
      },
      timestamp: '2026-09-14T00:00:00Z',
    } as any));

    activityServiceSpy.listActivities.mockReturnValue(of({
      success: true,
      message: 'OK',
      data: {
        content: [
          {
            id: 'act-exp',
            title: 'Atividade Expirada',
            description: 'Desc exp',
            deadline: '2020-01-01T00:00:00Z',
            isExpired: true,
            submissionCount: 0,
          },
          {
            id: 'act-open',
            title: 'Atividade Aberta',
            description: 'Desc aberta',
            deadline: '2099-12-31T23:59:59Z',
            isExpired: false,
            submissionCount: 0,
          },
        ],
        totalElements: 2,
        totalPages: 1,
        size: 20,
        page: 0,
        first: true,
        last: true,
      },
      timestamp: '2026-09-14T00:00:00Z',
    } as any));

    component.ngOnInit();
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent || '';
    expect(component.pendingActivities()[0].id).toBe('act-open');
    expect(component.pendingActivities()[1].id).toBe('act-exp');
    expect(component.openPendingCount()).toBe(1);
    expect(text).toContain('Prazo Expirado');
    expect(text).toContain('Prazo Encerrado — Acesso Bloqueado');
    expect(text).toContain('Expirado');
    expect(text).toContain('Prazo Encerrado');

    expect(component.isActivityExpired({ isExpired: false, deadline: '' })).toBe(false);
    expect(component.isSubmissionExpired({ ...mockSubmissions[1], isActivityExpired: false, activityDeadline: undefined })).toBe(false);

    component.setFilter('PENDING');
    expect(component.filteredSubmissions().length).toBe(0);
  });
});
