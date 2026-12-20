import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { TriggerListComponent } from '../trigger-list.component';
import { GttTriggerService } from '../../../services/gtt-trigger.service';
import { GttModuleService } from '../../../../module/services/gtt-module.service';
import { ToastService } from '../../../../../common/services/toast.service';
import { GttTrigger } from '../../../models/gtt-trigger.model';

describe('TriggerListComponent', () => {
  let component: TriggerListComponent;
  let fixture: ComponentFixture<TriggerListComponent>;
  let triggerServiceMock: {
    listTriggers: jest.Mock;
    updateStatus: jest.Mock;
    deleteTrigger: jest.Mock;
  };
  let moduleServiceMock: { getCatalog: jest.Mock };
  let toastServiceMock: { success: jest.Mock; error: jest.Mock };
  let routerMock: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  const mockTrigger: GttTrigger = {
    id: 'trig-1',
    moduleId: 'mod-1',
    moduleCode: 'C',
    moduleName: 'Cuidados',
    code: 'C1',
    name: 'Transfusão de sangue',
    description: 'Uso de hemoderivados',
    isActive: true,
  };

  beforeEach(async () => {
    triggerServiceMock = {
      listTriggers: jest.fn().mockReturnValue(
        of({
          success: true,
          data: {
            content: [mockTrigger],
            page: 0,
            size: 10,
            totalElements: 1,
            totalPages: 1,
            first: true,
            last: true,
          },
        })
      ),
      updateStatus: jest.fn().mockReturnValue(of({ success: true, data: mockTrigger })),
      deleteTrigger: jest.fn().mockReturnValue(of({ success: true })),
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
      imports: [TriggerListComponent],
      providers: [
        { provide: GttTriggerService, useValue: triggerServiceMock },
        { provide: GttModuleService, useValue: moduleServiceMock },
        { provide: ToastService, useValue: toastServiceMock },
        { provide: Router, useValue: routerMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(TriggerListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('deve carregar módulos e gatilhos na inicialização', () => {
    expect(moduleServiceMock.getCatalog).toHaveBeenCalled();
    expect(triggerServiceMock.listTriggers).toHaveBeenCalledWith(undefined, '', null, 0, 10, 'code,asc');
    expect(component.triggers().length).toBe(1);
    expect(component.availableModules().length).toBe(1);
  });

  it('deve tratar erro ao carregar gatilhos e passar moduleId quando selecionado', () => {
    component.selectedModuleId = 'mod-1';
    triggerServiceMock.listTriggers.mockReturnValueOnce(throwError(() => new Error('500')));
    component.loadTriggers();

    expect(triggerServiceMock.listTriggers).toHaveBeenCalledWith('mod-1', '', null, 0, 10, 'code,asc');
    expect(component.isLoading()).toBe(false);
  });

  it('deve aplicar debounce na busca textual, filtrar e paginar', fakeAsync(() => {
    component.currentPage = 3;
    component.searchQuery = 'C1';
    component.onSearchChange();
    component.onSearchChange();
    tick(350);

    expect(component.currentPage).toBe(0);
    component.onFilterChange();
    component.onPageChange(2);
    expect(component.currentPage).toBe(2);
  }));

  it('deve navegar para páginas dedicadas de criação e edição', () => {
    component.navigateToCreate();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/triggers/new']);

    component.navigateToEdit(mockTrigger);
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/triggers', 'trig-1', 'edit']);
  });

  it('deve alternar status de gatilho ativo e inativo (e ignorar se alvo for nulo)', () => {
    component.onConfirmStatusChange();
    expect(triggerServiceMock.updateStatus).not.toHaveBeenCalled();

    component.openStatusDialog(mockTrigger);
    component.onConfirmStatusChange();
    expect(triggerServiceMock.updateStatus).toHaveBeenCalledWith('trig-1', { isActive: false });
    expect(toastServiceMock.success).toHaveBeenCalled();

    component.openStatusDialog({ ...mockTrigger, isActive: false });
    component.onConfirmStatusChange();
    expect(triggerServiceMock.updateStatus).toHaveBeenCalledWith('trig-1', { isActive: true });
  });

  it('deve excluir gatilho após confirmação (e ignorar se alvo for nulo)', () => {
    component.onConfirmDelete();
    expect(triggerServiceMock.deleteTrigger).not.toHaveBeenCalled();

    component.openDeleteDialog(mockTrigger);
    component.onConfirmDelete();
    expect(triggerServiceMock.deleteTrigger).toHaveBeenCalledWith('trig-1');
    expect(toastServiceMock.success).toHaveBeenCalled();
  });
});
