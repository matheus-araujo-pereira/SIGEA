import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { ModuleFormComponent } from '../module-form.component';
import { GttModuleService } from '../../../services/gtt-module.service';
import { ToastService } from '../../../../../common/services/toast.service';

describe('ModuleFormComponent', () => {
  let component: ModuleFormComponent;
  let fixture: ComponentFixture<ModuleFormComponent>;
  let moduleServiceMock: {
    getModuleById: jest.Mock;
    createModule: jest.Mock;
    updateModule: jest.Mock;
  };
  let toastServiceMock: { success: jest.Mock; error: jest.Mock };
  let routerMock: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  const setup = async (id: string | null = null) => {
    moduleServiceMock = {
      getModuleById: jest.fn(),
      createModule: jest.fn(),
      updateModule: jest.fn(),
    };
    toastServiceMock = { success: jest.fn(), error: jest.fn() };
    routerMock = {
      navigate: jest.fn().mockResolvedValue(true),
      navigateByUrl: jest.fn().mockResolvedValue(true),
    };

    await TestBed.configureTestingModule({
      imports: [ModuleFormComponent],
      providers: [
        { provide: GttModuleService, useValue: moduleServiceMock },
        { provide: ToastService, useValue: toastServiceMock },
        { provide: Router, useValue: routerMock },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap(id ? { id } : {}) } },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ModuleFormComponent);
    component = fixture.componentInstance;
  };

  it('deve inicializar em modo criação quando não houver :id na rota', async () => {
    await setup(null);
    fixture.detectChanges();

    expect(component.isEditing()).toBe(false);
    expect(moduleServiceMock.getModuleById).not.toHaveBeenCalled();
  });

  it('deve carregar dados do módulo em modo edição (incluindo descrição nula)', async () => {
    await setup('mod-1');
    moduleServiceMock.getModuleById.mockReturnValue(
      of({
        success: true,
        data: { id: 'mod-1', code: 'C', name: 'Cuidados', description: null, isActive: true },
      })
    );

    fixture.detectChanges();

    expect(component.isEditing()).toBe(true);
    expect(moduleServiceMock.getModuleById).toHaveBeenCalledWith('mod-1');
    expect(component.form.getRawValue()).toEqual({ code: 'C', name: 'Cuidados', description: '' });
    expect(component.isLoading()).toBe(false);
  });

  it('deve exibir erro e retornar à listagem se falhar ao carregar módulo por ID', async () => {
    await setup('mod-invalido');
    moduleServiceMock.getModuleById.mockReturnValue(throwError(() => new Error('404')));

    fixture.detectChanges();

    expect(component.isLoading()).toBe(false);
    expect(toastServiceMock.error).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/modules']);
  });

  it('deve marcar campos como tocados e não submeter quando formulário for inválido', async () => {
    await setup(null);
    fixture.detectChanges();

    component.onSubmit();

    expect(component.form.touched).toBe(true);
    expect(moduleServiceMock.createModule).not.toHaveBeenCalled();
  });

  it('deve criar módulo com sucesso e navegar de volta à listagem', async () => {
    await setup(null);
    moduleServiceMock.createModule.mockReturnValue(of({ success: true, data: { id: 'mod-2' } }));
    fixture.detectChanges();

    component.form.setValue({ code: 'M', name: 'Medicação', description: 'Gatilhos de medicação' });
    component.onSubmit();

    expect(moduleServiceMock.createModule).toHaveBeenCalledWith({
      code: 'M',
      name: 'Medicação',
      description: 'Gatilhos de medicação',
    });
    expect(toastServiceMock.success).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/modules']);
    expect(component.isSaving()).toBe(false);
  });

  it('deve resetar isSaving ao falhar criação', async () => {
    await setup(null);
    moduleServiceMock.createModule.mockReturnValue(throwError(() => new Error('500')));
    fixture.detectChanges();

    component.form.setValue({ code: 'M', name: 'Medicação', description: '' });
    component.onSubmit();

    expect(component.isSaving()).toBe(false);
  });

  it('deve atualizar módulo com sucesso e navegar à listagem', async () => {
    await setup('mod-1');
    moduleServiceMock.getModuleById.mockReturnValue(
      of({
        success: true,
        data: { id: 'mod-1', code: 'C', name: 'Cuidados', description: 'Desc', isActive: true },
      })
    );
    moduleServiceMock.updateModule.mockReturnValue(of({ success: true, data: { id: 'mod-1' } }));
    fixture.detectChanges();

    component.form.patchValue({ name: 'Cuidados Atualizado' });
    component.onSubmit();

    expect(moduleServiceMock.updateModule).toHaveBeenCalledWith('mod-1', {
      code: 'C',
      name: 'Cuidados Atualizado',
      description: 'Desc',
    });
    expect(toastServiceMock.success).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/modules']);
  });

  it('deve resetar isSaving ao falhar atualização', async () => {
    await setup('mod-1');
    moduleServiceMock.getModuleById.mockReturnValue(
      of({
        success: true,
        data: { id: 'mod-1', code: 'C', name: 'Cuidados', description: 'Desc', isActive: true },
      })
    );
    moduleServiceMock.updateModule.mockReturnValue(throwError(() => new Error('500')));
    fixture.detectChanges();

    component.onSubmit();

    expect(component.isSaving()).toBe(false);
  });

  it('deve navegar à listagem ao cancelar', async () => {
    await setup(null);
    fixture.detectChanges();

    component.onCancel();

    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/modules']);
  });
});
