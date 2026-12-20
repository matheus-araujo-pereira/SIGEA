import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { TriggerFormComponent } from '../trigger-form.component';
import { GttTriggerService } from '../../../services/gtt-trigger.service';
import { GttModuleService } from '../../../../module/services/gtt-module.service';
import { ToastService } from '../../../../../common/services/toast.service';

describe('TriggerFormComponent', () => {
  let component: TriggerFormComponent;
  let fixture: ComponentFixture<TriggerFormComponent>;
  let triggerServiceMock: {
    getTriggerById: jest.Mock;
    createTrigger: jest.Mock;
    updateTrigger: jest.Mock;
  };
  let moduleServiceMock: { getCatalog: jest.Mock };
  let toastServiceMock: { success: jest.Mock; error: jest.Mock };
  let routerMock: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  const setup = async (id: string | null = null) => {
    triggerServiceMock = {
      getTriggerById: jest.fn(),
      createTrigger: jest.fn(),
      updateTrigger: jest.fn(),
    };
    moduleServiceMock = {
      getCatalog: jest.fn().mockReturnValue(
        of({
          success: true,
          data: [{ id: 'mod-1', code: 'C', name: 'Cuidados', isActive: true }],
        })
      ),
    };
    toastServiceMock = { success: jest.fn(), error: jest.fn() };
    routerMock = {
      navigate: jest.fn().mockResolvedValue(true),
      navigateByUrl: jest.fn().mockResolvedValue(true),
    };

    await TestBed.configureTestingModule({
      imports: [TriggerFormComponent],
      providers: [
        { provide: GttTriggerService, useValue: triggerServiceMock },
        { provide: GttModuleService, useValue: moduleServiceMock },
        { provide: ToastService, useValue: toastServiceMock },
        { provide: Router, useValue: routerMock },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap(id ? { id } : {}) } },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(TriggerFormComponent);
    component = fixture.componentInstance;
  };

  it('deve carregar módulos ativos e iniciar em modo criação sem :id', async () => {
    await setup(null);
    fixture.detectChanges();

    expect(component.isEditing()).toBe(false);
    expect(moduleServiceMock.getCatalog).toHaveBeenCalled();
    expect(component.modules().length).toBe(1);
    expect(triggerServiceMock.getTriggerById).not.toHaveBeenCalled();
  });

  it('deve carregar gatilho em modo edição quando :id estiver presente', async () => {
    await setup('trig-1');
    triggerServiceMock.getTriggerById.mockReturnValue(
      of({
        success: true,
        data: {
          id: 'trig-1',
          moduleId: 'mod-1',
          code: 'C1',
          name: 'Transfusão de sangue',
          description: 'Investigar uso de hemoderivados.',
          isActive: true,
        },
      })
    );

    fixture.detectChanges();

    expect(component.isEditing()).toBe(true);
    expect(component.form.getRawValue()).toEqual({
      moduleId: 'mod-1',
      code: 'C1',
      name: 'Transfusão de sangue',
      description: 'Investigar uso de hemoderivados.',
    });
    expect(component.isLoading()).toBe(false);
  });

  it('deve exibir erro e retornar à listagem se falhar ao carregar gatilho por ID', async () => {
    await setup('trig-err');
    triggerServiceMock.getTriggerById.mockReturnValue(throwError(() => new Error('404')));

    fixture.detectChanges();

    expect(component.isLoading()).toBe(false);
    expect(toastServiceMock.error).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/triggers']);
  });

  it('não deve submeter formulário inválido', async () => {
    await setup(null);
    fixture.detectChanges();

    component.onSubmit();

    expect(component.form.touched).toBe(true);
    expect(triggerServiceMock.createTrigger).not.toHaveBeenCalled();
  });

  it('deve cadastrar novo gatilho com sucesso e navegar à listagem', async () => {
    await setup(null);
    triggerServiceMock.createTrigger.mockReturnValue(of({ success: true, data: { id: 'trig-2' } }));
    fixture.detectChanges();

    component.form.setValue({
      moduleId: 'mod-1',
      code: 'C2',
      name: 'Código Azul',
      description: 'Parada cardiorrespiratória.',
    });
    component.onSubmit();

    expect(triggerServiceMock.createTrigger).toHaveBeenCalledWith({
      moduleId: 'mod-1',
      code: 'C2',
      name: 'Código Azul',
      description: 'Parada cardiorrespiratória.',
    });
    expect(toastServiceMock.success).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/triggers']);
  });

  it('deve resetar isSaving ao falhar criação de gatilho', async () => {
    await setup(null);
    triggerServiceMock.createTrigger.mockReturnValue(throwError(() => new Error('500')));
    fixture.detectChanges();

    component.form.setValue({
      moduleId: 'mod-1',
      code: 'C2',
      name: 'Código Azul',
      description: 'Parada cardiorrespiratória.',
    });
    component.onSubmit();

    expect(component.isSaving()).toBe(false);
  });

  it('deve atualizar gatilho com sucesso e navegar à listagem', async () => {
    await setup('trig-1');
    triggerServiceMock.getTriggerById.mockReturnValue(
      of({
        success: true,
        data: {
          id: 'trig-1',
          moduleId: 'mod-1',
          code: 'C1',
          name: 'Transfusão',
          description: 'Desc',
          isActive: true,
        },
      })
    );
    triggerServiceMock.updateTrigger.mockReturnValue(of({ success: true, data: { id: 'trig-1' } }));
    fixture.detectChanges();

    component.onSubmit();

    expect(triggerServiceMock.updateTrigger).toHaveBeenCalledWith('trig-1', {
      moduleId: 'mod-1',
      code: 'C1',
      name: 'Transfusão',
      description: 'Desc',
    });
    expect(toastServiceMock.success).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/triggers']);
  });

  it('deve resetar isSaving ao falhar atualização de gatilho', async () => {
    await setup('trig-1');
    triggerServiceMock.getTriggerById.mockReturnValue(
      of({
        success: true,
        data: {
          id: 'trig-1',
          moduleId: 'mod-1',
          code: 'C1',
          name: 'Transfusão',
          description: 'Desc',
          isActive: true,
        },
      })
    );
    triggerServiceMock.updateTrigger.mockReturnValue(throwError(() => new Error('500')));
    fixture.detectChanges();

    component.onSubmit();

    expect(component.isSaving()).toBe(false);
  });

  it('deve navegar à listagem ao cancelar', async () => {
    await setup(null);
    fixture.detectChanges();

    component.onCancel();

    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/triggers']);
  });
});
