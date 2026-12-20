import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap } from '@angular/router';
import { of, throwError } from 'rxjs';
import { SeverityFormComponent } from '../severity-form.component';
import { HarmSeverityService } from '../../../services/harm-severity.service';
import { ToastService } from '../../../../../common/services/toast.service';

describe('SeverityFormComponent', () => {
  let component: SeverityFormComponent;
  let fixture: ComponentFixture<SeverityFormComponent>;
  let severityServiceMock: {
    getSeverityById: jest.Mock;
    createSeverity: jest.Mock;
    updateSeverity: jest.Mock;
  };
  let toastServiceMock: { success: jest.Mock; error: jest.Mock };
  let routerMock: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  const setup = async (id: string | null = null) => {
    severityServiceMock = {
      getSeverityById: jest.fn(),
      createSeverity: jest.fn(),
      updateSeverity: jest.fn(),
    };
    toastServiceMock = { success: jest.fn(), error: jest.fn() };
    routerMock = {
      navigate: jest.fn().mockResolvedValue(true),
      navigateByUrl: jest.fn().mockResolvedValue(true),
    };

    await TestBed.configureTestingModule({
      imports: [SeverityFormComponent],
      providers: [
        { provide: HarmSeverityService, useValue: severityServiceMock },
        { provide: ToastService, useValue: toastServiceMock },
        { provide: Router, useValue: routerMock },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { paramMap: convertToParamMap(id ? { id } : {}) } },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(SeverityFormComponent);
    component = fixture.componentInstance;
  };

  it('deve iniciar em modo criação quando não houver :id na rota', async () => {
    await setup(null);
    fixture.detectChanges();

    expect(component.isEditing()).toBe(false);
    expect(severityServiceMock.getSeverityById).not.toHaveBeenCalled();
  });

  it('deve carregar categoria de gravidade em modo edição por :id', async () => {
    await setup('sev-1');
    severityServiceMock.getSeverityById.mockReturnValue(
      of({
        success: true,
        data: {
          id: 'sev-1',
          categoryLetter: 'E',
          name: 'Dano temporário',
          description: 'Necessitou intervenção.',
          isHarm: true,
          isActive: true,
        },
      })
    );

    fixture.detectChanges();

    expect(component.isEditing()).toBe(true);
    expect(component.form.getRawValue()).toEqual({
      categoryLetter: 'E',
      name: 'Dano temporário',
      description: 'Necessitou intervenção.',
      isHarm: true,
    });
    expect(component.isLoading()).toBe(false);
  });

  it('deve exibir erro e retornar à listagem se falhar ao carregar gravidade por ID', async () => {
    await setup('sev-err');
    severityServiceMock.getSeverityById.mockReturnValue(throwError(() => new Error('404')));

    fixture.detectChanges();

    expect(component.isLoading()).toBe(false);
    expect(toastServiceMock.error).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/severities']);
  });

  it('não deve submeter formulário inválido', async () => {
    await setup(null);
    fixture.detectChanges();

    component.onSubmit();

    expect(component.form.touched).toBe(true);
    expect(severityServiceMock.createSeverity).not.toHaveBeenCalled();
  });

  it('deve criar categoria normalizando letra em maiúsculo e navegar à listagem', async () => {
    await setup(null);
    severityServiceMock.createSeverity.mockReturnValue(of({ success: true, data: { id: 'sev-2' } }));
    fixture.detectChanges();

    component.form.setValue({
      categoryLetter: ' f ',
      name: ' Dano temporário com internação ',
      description: ' Prolongou internação ',
      isHarm: true,
    });
    component.onSubmit();

    expect(severityServiceMock.createSeverity).toHaveBeenCalledWith({
      categoryLetter: 'F',
      name: 'Dano temporário com internação',
      description: 'Prolongou internação',
      isHarm: true,
    });
    expect(toastServiceMock.success).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/severities']);
  });

  it('deve resetar isSaving ao falhar criação', async () => {
    await setup(null);
    severityServiceMock.createSeverity.mockReturnValue(throwError(() => new Error('500')));
    fixture.detectChanges();

    component.form.setValue({
      categoryLetter: 'A',
      name: 'Circunstância',
      description: 'Capacidade de causar erro',
      isHarm: false,
    });
    component.onSubmit();

    expect(component.isSaving()).toBe(false);
  });

  it('deve atualizar categoria existente e navegar à listagem', async () => {
    await setup('sev-1');
    severityServiceMock.getSeverityById.mockReturnValue(
      of({
        success: true,
        data: {
          id: 'sev-1',
          categoryLetter: 'e',
          name: 'Dano temporário',
          description: 'Intervenção',
          isHarm: true,
          isActive: true,
        },
      })
    );
    severityServiceMock.updateSeverity.mockReturnValue(of({ success: true, data: { id: 'sev-1' } }));
    fixture.detectChanges();

    component.onSubmit();

    expect(severityServiceMock.updateSeverity).toHaveBeenCalledWith('sev-1', {
      categoryLetter: 'E',
      name: 'Dano temporário',
      description: 'Intervenção',
      isHarm: true,
    });
    expect(toastServiceMock.success).toHaveBeenCalled();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/severities']);
  });

  it('deve resetar isSaving ao falhar atualização', async () => {
    await setup('sev-1');
    severityServiceMock.getSeverityById.mockReturnValue(
      of({
        success: true,
        data: {
          id: 'sev-1',
          categoryLetter: 'E',
          name: 'Dano temporário',
          description: 'Intervenção',
          isHarm: true,
          isActive: true,
        },
      })
    );
    severityServiceMock.updateSeverity.mockReturnValue(throwError(() => new Error('500')));
    fixture.detectChanges();

    component.onSubmit();

    expect(component.isSaving()).toBe(false);
  });

  it('deve navegar à listagem ao cancelar', async () => {
    await setup(null);
    fixture.detectChanges();

    component.onCancel();

    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/severities']);
  });
});
