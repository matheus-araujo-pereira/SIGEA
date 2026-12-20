import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { ModuleListComponent } from '../module-list.component';
import { GttModuleService } from '../../../services/gtt-module.service';
import { ToastService } from '../../../../../common/services/toast.service';
import { GttModule } from '../../../models/gtt-module.model';

describe('ModuleListComponent', () => {
  let component: ModuleListComponent;
  let fixture: ComponentFixture<ModuleListComponent>;
  let moduleServiceMock: {
    listModules: jest.Mock;
    updateStatus: jest.Mock;
    deleteModule: jest.Mock;
  };
  let toastServiceMock: { success: jest.Mock; error: jest.Mock };
  let routerMock: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  const mockModule: GttModule = {
    id: 'mod-1',
    code: 'C',
    name: 'Cuidados',
    description: 'Módulo de cuidados',
    isActive: true,
    triggerCount: 15,
  };

  beforeEach(async () => {
    moduleServiceMock = {
      listModules: jest.fn().mockReturnValue(
        of({
          success: true,
          data: {
            content: [mockModule],
            page: 0,
            size: 10,
            totalElements: 1,
            totalPages: 1,
            first: true,
            last: true,
          },
        })
      ),
      updateStatus: jest.fn().mockReturnValue(of({ success: true, data: mockModule })),
      deleteModule: jest.fn().mockReturnValue(of({ success: true })),
    };
    toastServiceMock = { success: jest.fn(), error: jest.fn() };
    routerMock = {
      navigate: jest.fn().mockResolvedValue(true),
      navigateByUrl: jest.fn().mockResolvedValue(true),
    };

    await TestBed.configureTestingModule({
      imports: [ModuleListComponent],
      providers: [
        { provide: GttModuleService, useValue: moduleServiceMock },
        { provide: ToastService, useValue: toastServiceMock },
        { provide: Router, useValue: routerMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ModuleListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('deve carregar módulos na inicialização', () => {
    expect(moduleServiceMock.listModules).toHaveBeenCalledWith('', null, 0, 10, 'code,asc');
    expect(component.modules().length).toBe(1);
    expect(component.isLoading()).toBe(false);
  });

  it('deve tratar erro ao carregar módulos', () => {
    moduleServiceMock.listModules.mockReturnValueOnce(throwError(() => new Error('500')));
    component.loadModules();
    expect(component.isLoading()).toBe(false);
  });

  it('deve aplicar debounce na busca textual e resetar página', fakeAsync(() => {
    component.currentPage = 2;
    component.searchQuery = 'Cui';
    component.onSearchChange();
    component.onSearchChange();
    tick(350);

    expect(component.currentPage).toBe(0);
    expect(moduleServiceMock.listModules).toHaveBeenCalledWith('Cui', null, 0, 10, 'code,asc');
  }));

  it('deve filtrar por status e mudar de página', () => {
    component.selectedStatus = false;
    component.onFilterChange();
    expect(component.currentPage).toBe(0);

    component.onPageChange(1);
    expect(component.currentPage).toBe(1);
  });

  it('deve navegar para páginas dedicadas de criação e edição', () => {
    component.navigateToCreate();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/modules/new']);

    component.navigateToEdit(mockModule);
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/modules', 'mod-1', 'edit']);
  });

  it('deve alternar status de módulo ativo e inativo (e ignorar quando alvo for nulo)', () => {
    component.onConfirmStatusChange();
    expect(moduleServiceMock.updateStatus).not.toHaveBeenCalled();

    component.openStatusDialog(mockModule);
    expect(component.isStatusDialogOpen()).toBe(true);
    component.onConfirmStatusChange();
    expect(moduleServiceMock.updateStatus).toHaveBeenCalledWith('mod-1', { isActive: false });
    expect(toastServiceMock.success).toHaveBeenCalled();

    component.openStatusDialog({ ...mockModule, isActive: false });
    component.onConfirmStatusChange();
    expect(moduleServiceMock.updateStatus).toHaveBeenCalledWith('mod-1', { isActive: true });
  });

  it('deve excluir módulo após confirmação (e ignorar quando alvo for nulo)', () => {
    component.onConfirmDelete();
    expect(moduleServiceMock.deleteModule).not.toHaveBeenCalled();

    component.openDeleteDialog(mockModule);
    expect(component.isDeleteDialogOpen()).toBe(true);
    component.onConfirmDelete();

    expect(moduleServiceMock.deleteModule).toHaveBeenCalledWith('mod-1');
    expect(toastServiceMock.success).toHaveBeenCalled();
  });
});
