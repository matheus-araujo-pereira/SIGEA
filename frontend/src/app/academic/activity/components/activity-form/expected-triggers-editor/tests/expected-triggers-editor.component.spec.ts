import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormArray, FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ExpectedTriggersEditorComponent } from '../expected-triggers-editor.component';
import { GttTrigger } from '../../../../../../gtt/trigger/models/gtt-trigger.model';
import { HarmSeverity } from '../../../../../../gtt/severity/models/harm-severity.model';

describe('ExpectedTriggersEditorComponent', () => {
  let component: ExpectedTriggersEditorComponent;
  let fixture: ComponentFixture<ExpectedTriggersEditorComponent>;
  let fb: FormBuilder;

  const mockTriggers: GttTrigger[] = [
    {
      id: 't1',
      moduleId: 'm1',
      moduleCode: 'MEDICACAO',
      moduleName: 'Medicação',
      code: 'M5',
      name: 'Elevação de creatinina',
      description: 'Desc',
      isActive: true,
      createdAt: '2026-01-01T00:00:00Z'
    }
  ];

  const mockSeverities: HarmSeverity[] = [
    {
      id: 's1',
      categoryLetter: 'F',
      name: 'Dano temporário com hospitalização',
      description: 'Desc',
      isHarm: true,
      isActive: true
    }
  ];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ExpectedTriggersEditorComponent, ReactiveFormsModule]
    }).compileComponents();

    fb = TestBed.inject(FormBuilder);
    fixture = TestBed.createComponent(ExpectedTriggersEditorComponent);
    component = fixture.componentInstance;
    component.expectedTriggersArray = new FormArray([
      fb.group({
        triggerCode: ['M5'],
        expectedSeverityCode: ['F'],
        clinicalRationale: ['Lesão renal aguda']
      })
    ]);
    component.availableTriggers = mockTriggers;
    component.availableSeverities = mockSeverities;
  });

  it('deve iniciar recolhido e emitir toggleExpand ao clicar no cabeçalho', () => {
    component.isExpanded = false;
    fixture.detectChanges();

    const toggleSpy = jest.spyOn(component.toggleExpand, 'emit');
    const toggleBtn = fixture.nativeElement.querySelector('button[aria-expanded="false"]') as HTMLButtonElement;
    expect(toggleBtn).toBeTruthy();
    expect(fixture.nativeElement.textContent).toContain('1 gatilho(s)');

    toggleBtn.click();
    expect(toggleSpy).toHaveBeenCalled();
  });

  it('deve exibir campos e emitir addTrigger e removeTrigger quando expandido', () => {
    component.isExpanded = true;
    fixture.detectChanges();

    const addSpy = jest.spyOn(component.addTrigger, 'emit');
    const removeSpy = jest.spyOn(component.removeTrigger, 'emit');

    const buttons = Array.from(fixture.nativeElement.querySelectorAll('button')) as HTMLButtonElement[];
    const addButton = buttons.find((b) => b.textContent?.includes('Adicionar Gatilho ao Gabarito'));
    const removeButton = fixture.nativeElement.querySelector('button[title="Remover gatilho do gabarito"]') as HTMLButtonElement;

    addButton?.click();
    removeButton.click();

    expect(addSpy).toHaveBeenCalled();
    expect(removeSpy).toHaveBeenCalledWith(0);
  });

  it('deve exibir mensagem de vazio quando não houver gatilhos no gabarito', () => {
    component.isExpanded = true;
    component.expectedTriggersArray = new FormArray<any>([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Nenhum gatilho configurado no gabarito padrão-ouro');
  });
});
