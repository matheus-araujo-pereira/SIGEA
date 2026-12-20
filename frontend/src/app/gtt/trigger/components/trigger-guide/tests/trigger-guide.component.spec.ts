import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute } from '@angular/router';
import { TriggerGuideComponent } from '../trigger-guide.component';
import { GttTriggerService } from '../../../services/gtt-trigger.service';
import { GttModuleService } from '../../../../module/services/gtt-module.service';
import { GttTrigger } from '../../../models/gtt-trigger.model';
import { GttModule } from '../../../../module/models/gtt-module.model';
import { of, throwError } from 'rxjs';

describe('TriggerGuideComponent', () => {
  let component: TriggerGuideComponent;
  let fixture: ComponentFixture<TriggerGuideComponent>;
  let triggerServiceMock: { getCatalog: jest.Mock };
  let moduleServiceMock: { getCatalog: jest.Mock };

  const mockModules: GttModule[] = [
    {
      id: 'mod-2',
      code: 'MEDICACAO',
      name: 'Medicação',
      description: '',
      displayOrder: 2,
      isActive: true,
      triggerCount: 13,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'mod-1',
      code: 'CUIDADOS',
      name: 'Cuidados',
      description: '',
      displayOrder: 1,
      isActive: true,
      triggerCount: 15,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'mod-3',
      code: 'UTI',
      name: 'Cuidados Intensivos/Terapia Intensiva',
      description: '',
      displayOrder: 4,
      isActive: true,
      triggerCount: 4,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'mod-4',
      code: 'URGENCIA',
      name: 'Serviço de Urgência/Pronto Atendimento',
      description: '',
      displayOrder: 6,
      isActive: true,
      triggerCount: 2,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'mod-dup-b',
      code: 'B_MOD',
      name: 'Cuidados',
      description: '',
      displayOrder: 7,
      isActive: true,
      triggerCount: 0,
      createdAt: '2026-09-14T00:00:00Z',
    },
  ];

  const mockTriggers: GttTrigger[] = [
    {
      id: 'trig-10',
      moduleId: 'mod-1',
      moduleCode: 'CUIDADOS',
      moduleName: 'Cuidados',
      code: 'C10',
      name: 'Restrição física',
      description: 'Investigar uso de contenção',
      isActive: true,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'trig-2',
      moduleId: 'mod-2',
      moduleCode: 'MEDICACAO',
      moduleName: 'Medicação',
      code: 'M1',
      name: 'Naloxona',
      description: 'Investigar sobredose de opioides',
      isActive: true,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'trig-1',
      moduleId: 'mod-1',
      moduleCode: 'CUIDADOS',
      moduleName: 'Cuidados',
      code: 'C2',
      name: 'Parada cardiorrespiratória',
      description: 'Investigar parada inesperada',
      isActive: true,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'trig-0',
      moduleId: 'mod-1',
      moduleCode: 'CUIDADOS',
      moduleName: 'Cuidados',
      code: 'C1',
      name: 'Transfusão de sangue',
      description: 'Investigar sangramento',
      isActive: true,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'trig-alpha-a',
      moduleId: 'mod-1',
      moduleCode: 'CUIDADOS',
      moduleName: 'Cuidados',
      code: 'C01',
      name: 'Transfusão duplicada',
      description: 'Investigar caso de desempate',
      isActive: true,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'trig-nodigit',
      moduleId: 'mod-1',
      moduleCode: 'CUIDADOS',
      moduleName: 'Cuidados',
      code: 'CUSTOM',
      name: 'Gatilho sem dígito',
      description: 'Investigar sem parte numérica',
      isActive: true,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'trig-nodigit-2',
      moduleId: 'mod-1',
      moduleCode: 'CUIDADOS',
      moduleName: 'Cuidados',
      code: 'CUSTOM2',
      name: 'Gatilho customizado 2',
      description: 'Investigar desempate numérico com sem dígito',
      isActive: true,
      createdAt: '2026-09-14T00:00:00Z',
    },
    {
      id: 'trig-nodigit-dup',
      moduleId: 'mod-1',
      moduleCode: 'CUIDADOS',
      moduleName: 'Cuidados',
      code: 'CUSTOM',
      name: 'Gatilho sem dígito repetido',
      description: 'Investigar ambos sem parte numérica',
      isActive: true,
      createdAt: '2026-09-14T00:00:00Z',
    },
  ];

  beforeEach(async () => {
    triggerServiceMock = {
      getCatalog: jest.fn().mockReturnValue(of({ success: true, data: mockTriggers })),
    };
    moduleServiceMock = {
      getCatalog: jest.fn().mockReturnValue(of({ success: true, data: mockModules })),
    };

    await TestBed.configureTestingModule({
      imports: [TriggerGuideComponent],
      providers: [
        { provide: GttTriggerService, useValue: triggerServiceMock },
        { provide: GttModuleService, useValue: moduleServiceMock },
        {
          provide: ActivatedRoute,
          useValue: {
            queryParams: of({ moduleId: 'mod-1' }),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(TriggerGuideComponent);
    component = fixture.componentInstance;
  });

  it('deve inicializar ordenando módulos alfabeticamente e gatilhos em ordem natural com cards abertos', () => {
    fixture.detectChanges();
    expect(component.selectedModuleId).toBe('mod-1');
    expect(component.modules().map((m) => m.code)).toEqual([
      'B_MOD',
      'CUIDADOS',
      'UTI',
      'MEDICACAO',
      'URGENCIA',
    ]);
    expect(component.triggers().map((t) => t.code)).toEqual([
      'C01',
      'C1',
      'C2',
      'C10',
      'CUSTOM',
      'CUSTOM',
      'CUSTOM2',
      'M1',
    ]);

    const html = (fixture.nativeElement as HTMLElement).textContent || '';
    expect(html).toContain('Investigar sangramento');
    expect(html).toContain('Investigar uso de contenção');
  });

  it('deve retornar rótulos limpos de chips e cores temáticas dos módulos', () => {
    expect(component.getModuleChipLabel(mockModules[2])).toBe('Cuidados Intensivos');
    expect(component.getModuleChipLabel({ ...mockModules[2], code: 'I' })).toBe('Cuidados Intensivos');
    expect(component.getModuleChipLabel(mockModules[3])).toBe('Urgência/PA');
    expect(component.getModuleChipLabel({ ...mockModules[3], code: 'E' })).toBe('Urgência/PA');
    expect(component.getModuleChipLabel(mockModules[1])).toBe('Cuidados');

    expect(component.getModuleColor('C')).toContain('blue');
    expect(component.getModuleColor('CUIDADOS')).toContain('blue');
    expect(component.getModuleColor('M')).toContain('amber');
    expect(component.getModuleColor('MEDICACAO')).toContain('amber');
    expect(component.getModuleColor('S')).toContain('emerald');
    expect(component.getModuleColor('CIRURGICO')).toContain('emerald');
    expect(component.getModuleColor('I')).toContain('purple');
    expect(component.getModuleColor('UTI')).toContain('purple');
    expect(component.getModuleColor('P')).toContain('rose');
    expect(component.getModuleColor('PERINATAL')).toContain('rose');
    expect(component.getModuleColor('E')).toContain('orange');
    expect(component.getModuleColor('URGENCIA')).toContain('orange');
    expect(component.getModuleColor('OUTRO')).toContain('slate');
  });

  it('deve selecionar módulo e filtrar lista', () => {
    fixture.detectChanges();
    component.selectModule('mod-2');
    expect(component.selectedModuleId).toBe('mod-2');

    const filtered = component.filteredTriggers();
    expect(filtered.length).toBe(1);
    expect(filtered[0].code).toBe('M1');
  });

  it('deve filtrar gatilhos por busca textual', () => {
    fixture.detectChanges();
    component.selectModule('');
    component.searchQuery = 'Naloxona';

    const filtered = component.filteredTriggers();
    expect(filtered.length).toBe(1);
    expect(filtered[0].name).toBe('Naloxona');
  });

  it('deve tratar erro no carregamento de módulos', () => {
    moduleServiceMock.getCatalog.mockReturnValue(throwError(() => new Error('Falha')));
    component.loadData();
    expect(component.isLoading()).toBe(false);
  });

  it('deve tratar erro no carregamento de gatilhos', () => {
    triggerServiceMock.getCatalog.mockReturnValue(throwError(() => new Error('Falha')));
    component.loadData();
    expect(component.isLoading()).toBe(false);
  });
});
