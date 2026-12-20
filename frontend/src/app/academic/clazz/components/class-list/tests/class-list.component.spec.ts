import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { ClassListComponent } from '../class-list.component';
import { AcademicClassService } from '../../../services/academic-class.service';
import { AuthService } from '../../../../../auth/services/auth.service';
import { ToastService } from '../../../../../common/services/toast.service';
import { AcademicClassResponseDTO } from '../../../models/academic-class.model';

describe('ClassListComponent', () => {
  let component: ClassListComponent;
  let fixture: ComponentFixture<ClassListComponent>;
  let classServiceMock: {
    listClasses: jest.Mock;
    getMyClasses: jest.Mock;
    updateStatus: jest.Mock;
    deleteClass: jest.Mock;
  };
  let authServiceMock: { hasRole: jest.Mock };
  let toastServiceMock: { success: jest.Mock; error: jest.Mock };
  let routerMock: { url: string; navigate: jest.Mock; navigateByUrl: jest.Mock };

  const mockClass: AcademicClassResponseDTO = {
    id: 'c-1',
    subjectName: 'Enfermagem',
    classCode: 'T01',
    academicPeriod: '2026.2',
    formattedName: 'Enfermagem - T01 - 2026.2',
    professorId: 'p-1',
    professorName: 'Prof. Ana',
    professorEmail: 'ana@academico.ufs.br',
    studentCount: 15,
    isClosed: false,
    createdAt: '2026-09-01T00:00:00Z',
  };

  const pagePayload = {
    success: true,
    data: {
      content: [mockClass],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    },
  };

  beforeEach(async () => {
    classServiceMock = {
      listClasses: jest.fn().mockReturnValue(of(pagePayload)),
      getMyClasses: jest.fn().mockReturnValue(of(pagePayload)),
      updateStatus: jest.fn().mockReturnValue(of({ success: true, data: mockClass })),
      deleteClass: jest.fn().mockReturnValue(of({ success: true })),
    };
    authServiceMock = {
      hasRole: jest.fn().mockImplementation((roles: string[]) => roles.includes('ADMIN')),
    };
    toastServiceMock = { success: jest.fn(), error: jest.fn() };
    routerMock = {
      url: '/academic/classes',
      navigate: jest.fn().mockResolvedValue(true),
      navigateByUrl: jest.fn().mockResolvedValue(true),
    };

    await TestBed.configureTestingModule({
      imports: [ClassListComponent],
      providers: [
        { provide: AcademicClassService, useValue: classServiceMock },
        { provide: AuthService, useValue: authServiceMock },
        { provide: ToastService, useValue: toastServiceMock },
        { provide: Router, useValue: routerMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ClassListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('deve carregar todas as turmas para ADMIN e tratar erro', () => {
    expect(component.isAdmin).toBe(true);
    expect(component.isProfessor).toBe(false);
    expect(component.isMyClassesView).toBe(false);
    expect(classServiceMock.listClasses).toHaveBeenCalled();

    classServiceMock.listClasses.mockReturnValueOnce(throwError(() => new Error('500')));
    component.loadClasses();
    expect(toastServiceMock.error).toHaveBeenCalledWith('Erro ao carregar turmas.');
  });

  it('deve carregar Minhas Turmas para rota my-classes ou perfil não-ADMIN e tratar erro', () => {
    routerMock.url = '/academic/classes/my-classes';
    component.loadClasses();
    expect(classServiceMock.getMyClasses).toHaveBeenCalled();

    classServiceMock.getMyClasses.mockReturnValueOnce(throwError(() => new Error('500')));
    component.loadClasses();
    expect(toastServiceMock.error).toHaveBeenCalledWith('Erro ao carregar turmas.');
  });

  it('deve buscar, filtrar e paginar turmas', () => {
    component.searchQuery = 'Enf';
    component.onSearchChange();
    component.selectedStatus = false;
    component.onFilterChange();
    component.onPageChange(2);
    expect(classServiceMock.listClasses).toHaveBeenCalledWith('Enf', undefined, false, 2, 10);
  });

  it('deve navegar para detalhes, dashboard, criação e edição', () => {
    component.viewClassDetail('c-1');
    expect(routerMock.navigate).toHaveBeenCalledWith(['/academic/classes', 'c-1']);

    component.viewDashboard('c-1');
    expect(routerMock.navigate).toHaveBeenCalledWith(['/academic/classes', 'c-1', 'dashboard']);

    component.navigateToCreate();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/academic/classes/new']);

    component.navigateToEdit('c-1');
    expect(routerMock.navigate).toHaveBeenCalledWith(['/academic/classes', 'c-1', 'edit']);
  });

  it('deve encerrar/reabrir turma (sucesso e erro) e cancelar diálogo', () => {
    component.executeConfirmedAction(); // sem ação pendente

    component.confirmToggleStatus(mockClass);
    component.executeConfirmedAction();
    expect(classServiceMock.updateStatus).toHaveBeenCalledWith('c-1', true);

    component.confirmToggleStatus({ ...mockClass, isClosed: true });
    component.executeConfirmedAction();
    expect(classServiceMock.updateStatus).toHaveBeenCalledWith('c-1', false);

    classServiceMock.updateStatus.mockReturnValueOnce(
      throwError(() => ({ error: { message: 'Pendências de correção' } }))
    );
    component.confirmToggleStatus(mockClass);
    component.executeConfirmedAction();
    expect(toastServiceMock.error).toHaveBeenCalledWith('Pendências de correção');

    classServiceMock.updateStatus.mockReturnValueOnce(throwError(() => new Error('500')));
    component.confirmToggleStatus(mockClass);
    component.executeConfirmedAction();
    expect(toastServiceMock.error).toHaveBeenCalledWith('Erro ao alterar status da turma.');

    component.confirmToggleStatus(mockClass);
    component.closeConfirmDialog();
    expect(component.isConfirmDialogOpen()).toBe(false);
  });

  it('deve excluir turma (sucesso e erro)', () => {
    component.confirmDelete(mockClass);
    component.executeConfirmedAction();
    expect(classServiceMock.deleteClass).toHaveBeenCalledWith('c-1');

    classServiceMock.deleteClass.mockReturnValueOnce(
      throwError(() => ({ error: { message: 'Erro ao deletar' } }))
    );
    component.confirmDelete(mockClass);
    component.executeConfirmedAction();
    expect(toastServiceMock.error).toHaveBeenCalledWith('Erro ao deletar');

    classServiceMock.deleteClass.mockReturnValueOnce(throwError(() => new Error('500')));
    component.confirmDelete(mockClass);
    component.executeConfirmedAction();
    expect(toastServiceMock.error).toHaveBeenCalledWith('Erro ao excluir turma.');
  });
});
