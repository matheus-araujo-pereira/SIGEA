import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { ClassFormComponent } from '../class-form.component';
import { AcademicClassService } from '../../../services/academic-class.service';
import { UserService } from '../../../../../user/services/user.service';
import { ToastService } from '../../../../../common/services/toast.service';

describe('ClassFormComponent', () => {
  let component: ClassFormComponent;
  let fixture: ComponentFixture<ClassFormComponent>;
  let classServiceMock: {
    getClassById: jest.Mock;
    createClass: jest.Mock;
    updateClass: jest.Mock;
  };
  let userServiceMock: { listUsers: jest.Mock };
  let toastServiceMock: { success: jest.Mock; error: jest.Mock };
  let routerMock: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  const setup = async (id: string | null = null) => {
    classServiceMock = {
      getClassById: jest.fn(),
      createClass: jest.fn(),
      updateClass: jest.fn(),
    };
    userServiceMock = {
      listUsers: jest.fn().mockImplementation((_s, role) =>
        of({
          success: true,
          data: {
            content:
              role === 'PROFESSOR'
                ? [{ id: 'p-1', fullName: 'Prof. Ana', email: 'ana@academico.ufs.br', role: 'PROFESSOR' }]
                : [
                    {
                      id: 's-1',
                      fullName: 'Maria Silva',
                      email: 'maria@academico.ufs.br',
                      role: 'STUDENT',
                      registrationNumber: '20210001',
                    },
                    {
                      id: 's-2',
                      fullName: 'João Souza',
                      email: 'joao@academico.ufs.br',
                      role: 'STUDENT',
                      registrationNumber: null,
                    },
                  ],
          },
        })
      ),
    };
    toastServiceMock = { success: jest.fn(), error: jest.fn() };
    routerMock = {
      navigate: jest.fn().mockResolvedValue(true),
      navigateByUrl: jest.fn().mockResolvedValue(true),
    };

    await TestBed.configureTestingModule({
      imports: [ClassFormComponent],
      providers: [
        { provide: AcademicClassService, useValue: classServiceMock },
        { provide: UserService, useValue: userServiceMock },
        { provide: ToastService, useValue: toastServiceMock },
        { provide: Router, useValue: routerMock },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap(id ? { id } : {}) } },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ClassFormComponent);
    component = fixture.componentInstance;
  };

  it('deve carregar docentes/estudantes, filtrar busca local e alternar seleção', async () => {
    await setup(null);
    fixture.detectChanges();

    expect(component.isEditMode()).toBe(false);
    expect(component.professors().length).toBe(1);
    expect(component.students().length).toBe(2);
    expect(component.previewFormattedName()).toBe('Disciplina - TURMA - Período');

    component.studentSearch.set('20210001');
    expect(component.filteredStudents().length).toBe(1);
    component.studentSearch.set('joao@');
    expect(component.filteredStudents().length).toBe(1);
    component.studentSearch.set('');
    expect(component.filteredStudents().length).toBe(2);

    component.toggleStudent('s-1');
    expect(component.isStudentSelected('s-1')).toBe(true);
    component.toggleStudent('s-1');
    expect(component.isStudentSelected('s-1')).toBe(false);
  });

  it('deve carregar turma por :id em modo edição pré-selecionando alunos', async () => {
    await setup('c-1');
    classServiceMock.getClassById.mockReturnValue(
      of({
        success: true,
        data: {
          id: 'c-1',
          subjectName: 'Enfermagem',
          classCode: 'T01',
          academicPeriod: '2026.2',
          professorId: 'p-1',
          students: [{ id: 's-1' }],
        },
      })
    );
    fixture.detectChanges();

    expect(component.isEditMode()).toBe(true);
    expect(component.previewFormattedName()).toBe('Enfermagem - T01 - 2026.2');
    expect(component.selectedStudentIds()).toEqual(['s-1']);
    expect(component.isLoading()).toBe(false);
  });

  it('deve exibir erro e retornar à listagem se falhar ao carregar turma por :id', async () => {
    await setup('c-err');
    classServiceMock.getClassById.mockReturnValue(throwError(() => new Error('404')));
    fixture.detectChanges();

    expect(component.isLoading()).toBe(false);
    expect(toastServiceMock.error).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/academic/classes']);
  });

  it('não deve submeter formulário inválido', async () => {
    await setup(null);
    fixture.detectChanges();

    component.onSubmit();
    expect(component.form.touched).toBe(true);
    expect(classServiceMock.createClass).not.toHaveBeenCalled();
  });

  it('deve criar turma com sucesso e tratar erro com/sem mensagem da API', async () => {
    await setup(null);
    classServiceMock.createClass.mockReturnValueOnce(of({ success: true, data: { id: 'c-2' } }));
    fixture.detectChanges();

    component.form.setValue({
      subjectName: 'Enfermagem',
      classCode: 'T02',
      academicPeriod: '2026.2',
      professorId: 'p-1',
    });
    component.toggleStudent('s-1');
    component.onSubmit();

    expect(classServiceMock.createClass).toHaveBeenCalledWith({
      subjectName: 'Enfermagem',
      classCode: 'T02',
      academicPeriod: '2026.2',
      professorId: 'p-1',
      studentIds: ['s-1'],
    });
    expect(routerMock.navigate).toHaveBeenCalledWith(['/academic/classes']);

    classServiceMock.createClass.mockReturnValueOnce(
      throwError(() => ({ error: { message: 'Turma duplicada' } }))
    );
    component.onSubmit();
    expect(toastServiceMock.error).toHaveBeenCalledWith('Erro', 'Turma duplicada');

    classServiceMock.createClass.mockReturnValueOnce(throwError(() => new Error('500')));
    component.onSubmit();
    expect(toastServiceMock.error).toHaveBeenCalledWith('Erro', 'Erro ao criar turma.');
  });

  it('deve atualizar turma com sucesso e tratar erro com/sem mensagem', async () => {
    await setup('c-1');
    classServiceMock.getClassById.mockReturnValue(
      of({
        success: true,
        data: {
          id: 'c-1',
          subjectName: 'Enfermagem',
          classCode: 'T01',
          academicPeriod: '2026.2',
          professorId: 'p-1',
          students: [{ id: 's-1' }],
        },
      })
    );
    classServiceMock.updateClass.mockReturnValueOnce(of({ success: true, data: { id: 'c-1' } }));
    fixture.detectChanges();

    component.onSubmit();
    expect(classServiceMock.updateClass).toHaveBeenCalledWith('c-1', {
      subjectName: 'Enfermagem',
      classCode: 'T01',
      academicPeriod: '2026.2',
      professorId: 'p-1',
      studentIds: ['s-1'],
    });
    expect(routerMock.navigate).toHaveBeenCalledWith(['/academic/classes']);

    classServiceMock.updateClass.mockReturnValueOnce(
      throwError(() => ({ error: { message: 'Erro específico' } }))
    );
    component.onSubmit();
    expect(toastServiceMock.error).toHaveBeenCalledWith('Erro', 'Erro específico');

    classServiceMock.updateClass.mockReturnValueOnce(throwError(() => new Error('500')));
    component.onSubmit();
    expect(toastServiceMock.error).toHaveBeenCalledWith('Erro', 'Erro ao atualizar turma.');
  });

  it('deve navegar à listagem ao cancelar', async () => {
    await setup(null);
    fixture.detectChanges();

    component.onCancel();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/academic/classes']);
  });
});
