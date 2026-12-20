import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { UserListComponent } from '../user-list.component';
import { UserService } from '../../../services/user.service';
import { AuthService } from '../../../../auth/services/auth.service';
import { ToastService } from '../../../../common/services/toast.service';
import { User } from '../../../models/user.model';

describe('UserListComponent', () => {
  let component: UserListComponent;
  let fixture: ComponentFixture<UserListComponent>;
  let userServiceMock: {
    listUsers: jest.Mock;
    updateStatus: jest.Mock;
    resetPassword: jest.Mock;
    deleteUser: jest.Mock;
  };
  let authServiceMock: { currentUser: jest.Mock };
  let toastServiceMock: { success: jest.Mock; error: jest.Mock };
  let routerMock: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  const mockUser: User = {
    id: 'u-2',
    fullName: 'Estudante Teste',
    email: 'estudante@academico.ufs.br',
    role: 'STUDENT',
    registrationNumber: '202100114080',
    isActive: true,
    mustChangePassword: false,
  };

  beforeEach(async () => {
    userServiceMock = {
      listUsers: jest.fn().mockReturnValue(
        of({
          success: true,
          data: {
            content: [mockUser],
            page: 0,
            size: 10,
            totalElements: 1,
            totalPages: 1,
            first: true,
            last: true,
          },
        })
      ),
      updateStatus: jest.fn().mockReturnValue(of({ success: true, data: mockUser })),
      resetPassword: jest.fn().mockReturnValue(of({ success: true, data: mockUser })),
      deleteUser: jest.fn().mockReturnValue(of({ success: true })),
    };
    authServiceMock = {
      currentUser: jest.fn().mockReturnValue({ id: 'u-1', role: 'ADMIN' }),
    };
    toastServiceMock = { success: jest.fn(), error: jest.fn() };
    routerMock = {
      navigate: jest.fn().mockResolvedValue(true),
      navigateByUrl: jest.fn().mockResolvedValue(true),
    };

    await TestBed.configureTestingModule({
      imports: [UserListComponent],
      providers: [
        { provide: UserService, useValue: userServiceMock },
        { provide: AuthService, useValue: authServiceMock },
        { provide: ToastService, useValue: toastServiceMock },
        { provide: Router, useValue: routerMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(UserListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('deve carregar usuários na inicialização e tratar erro', () => {
    expect(userServiceMock.listUsers).toHaveBeenCalledWith('', '', null, 0, 10, 'fullName,asc');
    expect(component.users().length).toBe(1);

    userServiceMock.listUsers.mockReturnValueOnce(throwError(() => new Error('500')));
    component.loadUsers();
    expect(component.isLoading()).toBe(false);
  });

  it('deve aplicar debounce na busca textual, filtrar e paginar', fakeAsync(() => {
    component.currentPage = 2;
    component.searchQuery = 'Estudante';
    component.onSearchChange();
    component.onSearchChange();
    tick(350);

    expect(component.currentPage).toBe(0);
    component.selectedRole = 'STUDENT';
    component.onFilterChange();
    component.onPageChange(1);
    expect(component.currentPage).toBe(1);
  }));

  it('deve navegar para páginas dedicadas de criação e edição', () => {
    component.navigateToCreate();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/users/new']);

    component.navigateToEdit(mockUser);
    expect(routerMock.navigate).toHaveBeenCalledWith(['/users', 'u-2', 'edit']);
  });

  it('deve alternar status, redefinir senha e excluir usuário (ignorando alvo nulo)', () => {
    component.onConfirmStatusChange();
    component.onConfirmResetPassword();
    component.onConfirmDelete();
    expect(userServiceMock.updateStatus).not.toHaveBeenCalled();
    expect(userServiceMock.resetPassword).not.toHaveBeenCalled();
    expect(userServiceMock.deleteUser).not.toHaveBeenCalled();

    component.openStatusDialog(mockUser);
    component.onConfirmStatusChange();
    expect(userServiceMock.updateStatus).toHaveBeenCalledWith('u-2', { isActive: false });

    component.openStatusDialog({ ...mockUser, isActive: false });
    component.onConfirmStatusChange();
    expect(userServiceMock.updateStatus).toHaveBeenCalledWith('u-2', { isActive: true });

    component.openResetPasswordDialog(mockUser);
    component.onConfirmResetPassword();
    expect(userServiceMock.resetPassword).toHaveBeenCalledWith('u-2');

    component.openDeleteDialog(mockUser);
    component.onConfirmDelete();
    expect(userServiceMock.deleteUser).toHaveBeenCalledWith('u-2');
    expect(toastServiceMock.success).toHaveBeenCalled();
  });

  it('deve identificar o próprio usuário e estilizar badges RBAC', () => {
    expect(component.isSelf({ ...mockUser, id: 'u-1' })).toBe(true);
    expect(component.isSelf(mockUser)).toBe(false);
    expect(component.getRoleBadgeClasses('ADMIN')).toContain('bg-purple-100');
    expect(component.getRoleBadgeClasses('PROFESSOR')).toContain('bg-blue-100');
    expect(component.getRoleBadgeClasses('STUDENT')).toContain('bg-emerald-100');
  });
});
