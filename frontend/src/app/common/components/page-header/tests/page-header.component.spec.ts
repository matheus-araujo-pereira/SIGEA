import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { PageHeaderComponent } from '../page-header.component';

@Component({
  standalone: true,
  imports: [PageHeaderComponent],
  template: `
    <app-page-header title="Gestão de Usuários">
      <button headerActions type="button" id="custom-action">Novo Usuário</button>
    </app-page-header>
  `,
})
class TestHostComponent {}

describe('PageHeaderComponent', () => {
  let component: PageHeaderComponent;
  let fixture: ComponentFixture<PageHeaderComponent>;
  let routerMock: { navigate: jest.Mock; navigateByUrl: jest.Mock };

  beforeEach(async () => {
    routerMock = {
      navigate: jest.fn().mockResolvedValue(true),
      navigateByUrl: jest.fn().mockResolvedValue(true),
    };

    await TestBed.configureTestingModule({
      imports: [PageHeaderComponent, TestHostComponent],
      providers: [{ provide: Router, useValue: routerMock }],
    }).compileComponents();

    fixture = TestBed.createComponent(PageHeaderComponent);
    component = fixture.componentInstance;
    fixture.componentRef.setInput('title', 'Título Padrão');
  });

  it('deve criar o componente com apenas o título obrigatório e sem elementos opcionais', () => {
    fixture.detectChanges();

    const hostEl: HTMLElement = fixture.nativeElement;
    expect(component).toBeTruthy();
    expect(hostEl.querySelector('h1')?.textContent?.trim()).toBe('Título Padrão');
    expect(hostEl.querySelector('p')).toBeNull();
    expect(hostEl.querySelector('button')).toBeNull();
    expect(component.badgeClasses()).toContain('bg-slate-100');
  });

  it('deve renderizar eyebrow, eyebrowMeta, subtítulo e separador corretamente', () => {
    fixture.componentRef.setInput('eyebrow', 'Módulo GTT');
    fixture.componentRef.setInput('eyebrowMeta', 'Administração');
    fixture.componentRef.setInput('subtitle', 'Gerencie os módulos assistenciais do IHI.');
    fixture.detectChanges();

    const hostEl: HTMLElement = fixture.nativeElement;
    expect(hostEl.textContent).toContain('Módulo GTT');
    expect(hostEl.textContent).toContain('Administração');
    expect(hostEl.textContent).toContain('•');
    expect(hostEl.querySelector('p')?.textContent?.trim()).toBe(
      'Gerencie os módulos assistenciais do IHI.'
    );
  });

  it('deve renderizar corretamente todas as variantes de badge', () => {
    fixture.componentRef.setInput('badgeText', 'Ativo');

    fixture.componentRef.setInput('badgeVariant', 'info');
    fixture.detectChanges();
    expect(component.badgeClasses()).toContain('bg-clinical-50');

    fixture.componentRef.setInput('badgeVariant', 'success');
    fixture.detectChanges();
    expect(component.badgeClasses()).toContain('bg-emerald-50');

    fixture.componentRef.setInput('badgeVariant', 'warning');
    fixture.detectChanges();
    expect(component.badgeClasses()).toContain('bg-amber-50');

    fixture.componentRef.setInput('badgeVariant', 'neutral');
    fixture.detectChanges();
    expect(component.badgeClasses()).toContain('bg-slate-100');
  });

  it('deve exibir o botão Voltar, emitir backClick e não navegar quando backRoute for null', () => {
    fixture.componentRef.setInput('showBack', true);
    fixture.componentRef.setInput('backLabel', 'Voltar para Turmas');
    fixture.detectChanges();

    const backSpy = jest.fn();
    component.backClick.subscribe(backSpy);

    const button = fixture.nativeElement.querySelector('button') as HTMLButtonElement;
    expect(button).not.toBeNull();
    expect(button.textContent).toContain('Voltar para Turmas');

    button.click();

    expect(backSpy).toHaveBeenCalledTimes(1);
    expect(routerMock.navigate).not.toHaveBeenCalled();
    expect(routerMock.navigateByUrl).not.toHaveBeenCalled();
  });

  it('deve navegar via navigateByUrl quando backRoute for string e emitir backClick', () => {
    fixture.componentRef.setInput('showBack', true);
    fixture.componentRef.setInput('backRoute', '/users');
    fixture.detectChanges();

    const backSpy = jest.fn();
    component.backClick.subscribe(backSpy);

    const button = fixture.nativeElement.querySelector('button') as HTMLButtonElement;
    button.click();

    expect(backSpy).toHaveBeenCalledTimes(1);
    expect(routerMock.navigateByUrl).toHaveBeenCalledWith('/users');
    expect(routerMock.navigate).not.toHaveBeenCalled();
  });

  it('deve navegar via navigate quando backRoute for array de comandos e emitir backClick', () => {
    fixture.componentRef.setInput('showBack', true);
    fixture.componentRef.setInput('backRoute', ['/academic/classes', '123']);
    fixture.detectChanges();

    const backSpy = jest.fn();
    component.backClick.subscribe(backSpy);

    const button = fixture.nativeElement.querySelector('button') as HTMLButtonElement;
    button.click();

    expect(backSpy).toHaveBeenCalledTimes(1);
    expect(routerMock.navigate).toHaveBeenCalledWith(['/academic/classes', '123']);
    expect(routerMock.navigateByUrl).not.toHaveBeenCalled();
  });

  it('deve projetar ações customizadas via slot [headerActions]', () => {
    const hostFixture = TestBed.createComponent(TestHostComponent);
    hostFixture.detectChanges();

    const actionButton = hostFixture.nativeElement.querySelector('#custom-action');
    expect(actionButton).not.toBeNull();
    expect(actionButton.textContent.trim()).toBe('Novo Usuário');
  });
});
