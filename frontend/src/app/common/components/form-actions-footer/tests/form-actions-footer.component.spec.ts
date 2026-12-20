import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormActionsFooterComponent } from '../form-actions-footer.component';

describe('FormActionsFooterComponent', () => {
  let component: FormActionsFooterComponent;
  let fixture: ComponentFixture<FormActionsFooterComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FormActionsFooterComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(FormActionsFooterComponent);
    component = fixture.componentInstance;
  });

  it('deve renderizar os botões padrão de Cancelar e Salvar habilitados', () => {
    fixture.detectChanges();

    const buttons = fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>;
    expect(component).toBeTruthy();
    expect(buttons.length).toBe(2);
    expect(buttons[0].type).toBe('button');
    expect(buttons[0].textContent?.trim()).toBe('Cancelar');
    expect(buttons[0].disabled).toBe(false);
    expect(buttons[1].type).toBe('submit');
    expect(buttons[1].textContent?.trim()).toBe('Salvar');
    expect(buttons[1].disabled).toBe(false);
  });

  it('deve emitir o evento cancelled ao clicar no botão Cancelar', () => {
    fixture.detectChanges();

    const cancelSpy = jest.fn();
    component.cancelled.subscribe(cancelSpy);

    const cancelButton = fixture.nativeElement.querySelector('button[type="button"]') as HTMLButtonElement;
    cancelButton.click();

    expect(cancelSpy).toHaveBeenCalledTimes(1);
  });

  it('deve ocultar o botão Cancelar quando showCancel for false', () => {
    fixture.componentRef.setInput('showCancel', false);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('button[type="button"]')).toBeNull();
    expect(fixture.nativeElement.querySelector('button[type="submit"]')).not.toBeNull();
  });

  it('deve desabilitar o botão de envio quando submitDisabled for true', () => {
    fixture.componentRef.setInput('submitDisabled', true);
    fixture.detectChanges();

    const cancelButton = fixture.nativeElement.querySelector('button[type="button"]') as HTMLButtonElement;
    const submitButton = fixture.nativeElement.querySelector('button[type="submit"]') as HTMLButtonElement;

    expect(cancelButton.disabled).toBe(false);
    expect(submitButton.disabled).toBe(true);
  });

  it('deve exibir estado de carregamento com submittingLabel e desabilitar ambos os botões', () => {
    fixture.componentRef.setInput('cancelLabel', 'Descartar');
    fixture.componentRef.setInput('submitLabel', 'Criar Turma');
    fixture.componentRef.setInput('submittingLabel', 'Cadastrando...');
    fixture.componentRef.setInput('submitting', true);
    fixture.detectChanges();

    const cancelButton = fixture.nativeElement.querySelector('button[type="button"]') as HTMLButtonElement;
    const submitButton = fixture.nativeElement.querySelector('button[type="submit"]') as HTMLButtonElement;

    expect(cancelButton.textContent?.trim()).toBe('Descartar');
    expect(cancelButton.disabled).toBe(true);
    expect(submitButton.disabled).toBe(true);
    expect(submitButton.textContent?.trim()).toBe('Cadastrando...');
    expect(submitButton.querySelector('.animate-spin')).not.toBeNull();
  });
});
