import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EmptyStateComponent } from '../empty-state.component';

describe('EmptyStateComponent', () => {
  let component: EmptyStateComponent;
  let fixture: ComponentFixture<EmptyStateComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EmptyStateComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(EmptyStateComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('title', 'Nenhum registro encontrado');
  });

  it('deve renderizar apenas o título quando descrição e ação não forem informadas', () => {
    fixture.detectChanges();

    const hostEl: HTMLElement = fixture.nativeElement;
    expect(component).toBeTruthy();
    expect(hostEl.querySelector('h3')?.textContent?.trim()).toBe('Nenhum registro encontrado');
    expect(hostEl.querySelector('p')).toBeNull();
    expect(hostEl.querySelector('button')).toBeNull();
  });

  it('deve renderizar descrição e botão primário e emitir actionClick ao clicar', () => {
    fixture.componentRef.setInput('description', 'Cadastre um novo item para começar.');
    fixture.componentRef.setInput('actionLabel', 'Novo Registro');
    fixture.detectChanges();

    const actionSpy = jest.fn();
    component.actionClick.subscribe(actionSpy);

    const hostEl: HTMLElement = fixture.nativeElement;
    expect(hostEl.querySelector('p')?.textContent?.trim()).toBe(
      'Cadastre um novo item para começar.'
    );

    const button = hostEl.querySelector('button') as HTMLButtonElement;
    expect(button).not.toBeNull();
    expect(button.textContent?.trim()).toBe('Novo Registro');

    button.click();
    expect(actionSpy).toHaveBeenCalledTimes(1);
  });
});
