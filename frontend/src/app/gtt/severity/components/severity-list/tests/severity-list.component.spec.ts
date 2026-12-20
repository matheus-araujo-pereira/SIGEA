import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { SeverityListComponent } from '../severity-list.component';
import { HarmSeverityService } from '../../../services/harm-severity.service';
import { ToastService } from '../../../../../common/services/toast.service';
import { HarmSeverity } from '../../../models/harm-severity.model';

describe('SeverityListComponent', () => {
  let component: SeverityListComponent;
  let fixture: ComponentFixture<SeverityListComponent>;
  let severityServiceMock: {
    listSeverities: jest.Mock;
    updateStatus: jest.Mock;
    deleteSeverity: jest.Mock;
  };
  let toastServiceMock: { success: jest.Mock; error: jest.Mock };
  let routerMock: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  const mockSeverity: HarmSeverity = {
    id: 'sev-1',
    categoryLetter: 'E',
    name: 'Dano temporário',
    description: 'Necessitou intervenção.',
    isHarm: true,
    isActive: true,
  };

  beforeEach(async () => {
    severityServiceMock = {
      listSeverities: jest.fn().mockReturnValue(
        of({
          success: true,
          data: {
            content: [mockSeverity],
            page: 0,
            size: 10,
            totalElements: 1,
            totalPages: 1,
            first: true,
            last: true,
          },
        })
      ),
      updateStatus: jest.fn().mockReturnValue(of({ success: true, data: mockSeverity })),
      deleteSeverity: jest.fn().mockReturnValue(of({ success: true })),
    };
    toastServiceMock = { success: jest.fn(), error: jest.fn() };
    routerMock = {
      navigate: jest.fn().mockResolvedValue(true),
      navigateByUrl: jest.fn().mockResolvedValue(true),
    };

    await TestBed.configureTestingModule({
      imports: [SeverityListComponent],
      providers: [
        { provide: HarmSeverityService, useValue: severityServiceMock },
        { provide: ToastService, useValue: toastServiceMock },
        { provide: Router, useValue: routerMock },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(SeverityListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('deve carregar gravidades na inicialização', () => {
    expect(severityServiceMock.listSeverities).toHaveBeenCalledWith(
      '',
      null,
      null,
      0,
      10,
      'categoryLetter,asc'
    );
    expect(component.severities().length).toBe(1);
    expect(component.isLoading()).toBe(false);
  });

  it('deve tratar erro ao carregar gravidades', () => {
    severityServiceMock.listSeverities.mockReturnValueOnce(throwError(() => new Error('500')));
    component.loadSeverities();
    expect(component.isLoading()).toBe(false);
  });

  it('deve aplicar debounce na busca textual, filtrar e paginar', fakeAsync(() => {
    component.searchQuery = 'E';
    component.onSearchChange();
    component.onSearchChange();
    tick(300);

    expect(severityServiceMock.listSeverities).toHaveBeenCalledWith(
      'E',
      null,
      null,
      0,
      10,
      'categoryLetter,asc'
    );

    component.selectedHarmFilter = true;
    component.onFilterChange();
    component.onPageChange(1);
    expect(severityServiceMock.listSeverities).toHaveBeenCalledWith(
      'E',
      true,
      null,
      1,
      10,
      'categoryLetter,asc'
    );
  }));

  it('deve navegar para páginas dedicadas de criação e edição', () => {
    component.navigateToCreate();
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/severities/new']);

    component.navigateToEdit(mockSeverity);
    expect(routerMock.navigate).toHaveBeenCalledWith(['/admin/gtt/severities', 'sev-1', 'edit']);
  });

  it('deve alternar status de gravidade (sucesso, erro e alvo nulo)', () => {
    component.onConfirmStatusChange();
    expect(severityServiceMock.updateStatus).not.toHaveBeenCalled();

    component.openStatusDialog(mockSeverity);
    component.onConfirmStatusChange();
    expect(severityServiceMock.updateStatus).toHaveBeenCalledWith('sev-1', { isActive: false });
    expect(toastServiceMock.success).toHaveBeenCalled();

    component.openStatusDialog({ ...mockSeverity, isActive: false });
    component.onConfirmStatusChange();
    expect(severityServiceMock.updateStatus).toHaveBeenCalledWith('sev-1', { isActive: true });

    severityServiceMock.updateStatus.mockReturnValueOnce(throwError(() => new Error('500')));
    component.openStatusDialog(mockSeverity);
    component.onConfirmStatusChange();
    expect(component.isProcessingStatus()).toBe(false);
  });

  it('deve excluir gravidade (sucesso, erro e alvo nulo)', () => {
    component.onConfirmDelete();
    expect(severityServiceMock.deleteSeverity).not.toHaveBeenCalled();

    component.openDeleteDialog(mockSeverity);
    component.onConfirmDelete();
    expect(severityServiceMock.deleteSeverity).toHaveBeenCalledWith('sev-1');
    expect(toastServiceMock.success).toHaveBeenCalled();

    severityServiceMock.deleteSeverity.mockReturnValueOnce(throwError(() => new Error('500')));
    component.openDeleteDialog(mockSeverity);
    component.onConfirmDelete();
    expect(component.isDeleting()).toBe(false);
  });
});
