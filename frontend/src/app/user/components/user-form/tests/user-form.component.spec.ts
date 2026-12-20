import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { UserFormComponent } from '../user-form.component';
import { UserService } from '../../../services/user.service';
import { ToastService } from '../../../../common/services/toast.service';

describe('UserFormComponent', () => {
  let component: UserFormComponent;
  let fixture: ComponentFixture<UserFormComponent>;
  let userServiceMock: {
    getUserById: jest.Mock;
    createUser: jest.Mock;
    updateUser: jest.Mock;
  };
  let toastServiceMock: { success: jest.Mock; error: jest.Mock; info: jest.Mock };
  let routerMock: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  const setup = async (id: string | null = null) => {
    userServiceMock = {
      getUserById: jest.fn(),
      createUser: jest.fn(),
      updateUser: jest.fn(),
    };
    toastServiceMock = { success: jest.fn(), error: jest.fn(), info: jest.fn() };
    routerMock = {
      navigate: jest.fn().mockResolvedValue(true),
      navigateByUrl: jest.fn().mockResolvedValue(true),
    };

    Object.assign(navigator, {
      clipboard: { writeText: jest.fn().mockResolvedValue(undefined) },
    });

    await TestBed.configureTestingModule({
      imports: [UserFormComponent],
      providers: [
        { provide: UserService, useValue: userServiceMock },
        { provide: ToastService, useValue: toastServiceMock },
        { provide: Router, useValue: routerMock },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap(id ? { id } : {}) } },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(UserFormComponent);
    component = fixture.componentInstance;
  };

  it('deve iniciar em modo criação com matrícula obrigatória para STUDENT', async () => {
    await setup(null);
    fixture.detectChanges();

    expect(component.isEditing()).toBe(false);
    expect(component.isStudentSelected()).toBe(true);
    expect(userServiceMock.getUserById).not.toHaveBeenCalled();

    component.form.patchValue({ email: 'invalido@gmail.com' });
    component.form.get('email')?.markAsDirty();
    expect(component.hasEmailError()).toBe(true);

    component.form.patchValue({ role: 'PROFESSOR' });
    expect(component.isStudentSelected()).toBe(false);
    expect(component.form.get('registrationNumber')?.value).toBe('');
  });

  it('deve carregar usuário em modo edição por :id (com matrícula nula para PROFESSOR)', async () => {
    await setup('u-1');
    userServiceMock.getUserById.mockReturnValue(
      of({
        success: true,
        data: {
          id: 'u-1',
          fullName: 'Prof. Teste',
          email: 'prof@academico.ufs.br',
          role: 'PROFESSOR',
          registrationNumber: null,
          isActive: true,
        },
      })
    );
    fixture.detectChanges();

    expect(component.isEditing()).toBe(true);
    expect(component.form.getRawValue()).toEqual({
      fullName: 'Prof. Teste',
      email: 'prof@academico.ufs.br',
      role: 'PROFESSOR',
      registrationNumber: '',
    });
    expect(component.isLoading()).toBe(false);
  });

  it('deve exibir erro e retornar à listagem se falhar ao carregar usuário', async () => {
    await setup('u-err');
    userServiceMock.getUserById.mockReturnValue(throwError(() => new Error('404')));
    fixture.detectChanges();

    expect(component.isLoading()).toBe(false);
    expect(toastServiceMock.error).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/users']);
  });

  it('não deve submeter formulário inválido', async () => {
    await setup(null);
    fixture.detectChanges();

    component.onSubmit();
    expect(component.form.touched).toBe(true);
    expect(userServiceMock.createUser).not.toHaveBeenCalled();
  });

  it('deve criar STUDENT, exibir senha provisória, copiar, cadastrar outro e finalizar', async () => {
    jest.useFakeTimers();
    await setup(null);
    userServiceMock.createUser.mockReturnValue(
      of({
        success: true,
        data: { id: 'u-2', provisionalPassword: 'Temp@Password1' },
      })
    );
    fixture.detectChanges();

    component.form.setValue({
      fullName: 'Aluno Novo',
      email: 'aluno@academico.ufs.br',
      role: 'STUDENT',
      registrationNumber: '202600012345',
    });
    component.onSubmit();

    expect(userServiceMock.createUser).toHaveBeenCalledWith({
      fullName: 'Aluno Novo',
      email: 'aluno@academico.ufs.br',
      role: 'STUDENT',
      registrationNumber: '202600012345',
    });
    expect(component.createdPassword()).toBe('Temp@Password1');

    component.copyPassword();
    expect(navigator.clipboard.writeText).toHaveBeenCalledWith('Temp@Password1');
    expect(component.copied()).toBe(true);
    jest.advanceTimersByTime(2500);
    expect(component.copied()).toBe(false);
    jest.useRealTimers();

    component.createAnother();
    expect(component.createdPassword()).toBeNull();
    expect(component.form.get('role')?.value).toBe('STUDENT');

    // copyPassword quando createdPassword é null
    component.copyPassword();

    component.finishCreation();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/users']);
  });

  it('deve criar ADMIN sem senha provisória retornada e navegar à listagem', async () => {
    await setup(null);
    userServiceMock.createUser.mockReturnValue(of({ success: true, data: { id: 'u-3' } }));
    fixture.detectChanges();

    component.form.setValue({
      fullName: 'Admin Novo',
      email: 'admin@academico.ufs.br',
      role: 'ADMIN',
      registrationNumber: '',
    });
    component.onSubmit();

    expect(userServiceMock.createUser).toHaveBeenCalledWith({
      fullName: 'Admin Novo',
      email: 'admin@academico.ufs.br',
      role: 'ADMIN',
      registrationNumber: null,
    });
    expect(routerMock.navigate).toHaveBeenCalledWith(['/users']);
  });

  it('deve resetar isSaving ao falhar criação', async () => {
    await setup(null);
    userServiceMock.createUser.mockReturnValue(throwError(() => new Error('500')));
    fixture.detectChanges();

    component.form.setValue({
      fullName: 'Admin Novo',
      email: 'admin@academico.ufs.br',
      role: 'ADMIN',
      registrationNumber: '',
    });
    component.onSubmit();

    expect(component.isSaving()).toBe(false);
  });

  it('deve atualizar usuário STUDENT e PROFESSOR (e tratar erro de atualização)', async () => {
    await setup('u-1');
    userServiceMock.getUserById.mockReturnValue(
      of({
        success: true,
        data: {
          id: 'u-1',
          fullName: 'Aluno Existente',
          email: 'aluno@academico.ufs.br',
          role: 'STUDENT',
          registrationNumber: '202100114080',
          isActive: true,
        },
      })
    );
    userServiceMock.updateUser.mockReturnValueOnce(of({ success: true, data: { id: 'u-1' } }));
    fixture.detectChanges();

    component.onSubmit();
    expect(userServiceMock.updateUser).toHaveBeenCalledWith('u-1', {
      fullName: 'Aluno Existente',
      email: 'aluno@academico.ufs.br',
      role: 'STUDENT',
      registrationNumber: '202100114080',
    });
    expect(routerMock.navigate).toHaveBeenCalledWith(['/users']);

    component.form.patchValue({ role: 'PROFESSOR' });
    userServiceMock.updateUser.mockReturnValueOnce(throwError(() => new Error('500')));
    component.onSubmit();
    expect(userServiceMock.updateUser).toHaveBeenCalledWith('u-1', {
      fullName: 'Aluno Existente',
      email: 'aluno@academico.ufs.br',
      role: 'PROFESSOR',
      registrationNumber: null,
    });
    expect(component.isSaving()).toBe(false);
  });

  it('deve navegar à listagem ao cancelar', async () => {
    await setup(null);
    fixture.detectChanges();

    component.onCancel();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/users']);
  });
});
