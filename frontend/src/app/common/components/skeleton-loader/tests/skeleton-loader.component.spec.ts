import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SkeletonLoaderComponent } from '../skeleton-loader.component';

describe('SkeletonLoaderComponent', () => {
  let component: SkeletonLoaderComponent;
  let fixture: ComponentFixture<SkeletonLoaderComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SkeletonLoaderComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(SkeletonLoaderComponent);
    component = fixture.componentInstance;
  });

  it('deve criar o componente com variante tabular padrão e acessibilidade', () => {
    fixture.detectChanges();

    const hostEl: HTMLElement = fixture.nativeElement;
    const statusEl = hostEl.querySelector('[role="status"]');
    expect(component).toBeTruthy();
    expect(statusEl).not.toBeNull();
    expect(statusEl?.getAttribute('aria-busy')).toBe('true');
    expect(statusEl?.getAttribute('aria-live')).toBe('polite');
    expect(hostEl.querySelector('.sr-only')?.textContent?.trim()).toBe('Carregando conteúdo...');
    expect(component.rowIndexes()).toEqual([0, 1, 2, 3, 4]);
    expect(component.columnIndexes()).toEqual([0, 1, 2, 3]);
    expect(hostEl.innerHTML).toContain('motion-reduce:animate-none');
  });

  it('deve renderizar a variante dashboard com KPIs e painéis proporcionais', () => {
    fixture.componentRef.setInput('variant', 'dashboard');
    fixture.componentRef.setInput('ariaLabel', 'Carregando painel analítico...');
    fixture.detectChanges();

    const hostEl: HTMLElement = fixture.nativeElement;
    expect(hostEl.querySelector('.sr-only')?.textContent?.trim()).toBe('Carregando painel analítico...');
    expect(hostEl.querySelectorAll('.lg\\:grid-cols-4 > div').length).toBe(4);
  });

  it('deve renderizar a variante detail com banner e colunas proporcionais', () => {
    fixture.componentRef.setInput('variant', 'detail');
    fixture.detectChanges();

    const hostEl: HTMLElement = fixture.nativeElement;
    expect(hostEl.querySelector('.lg\\:col-span-7')).not.toBeNull();
    expect(hostEl.querySelector('.lg\\:col-span-5')).not.toBeNull();
  });

  it('deve renderizar a variante cards respeitando o número de linhas configurado', () => {
    fixture.componentRef.setInput('variant', 'cards');
    fixture.componentRef.setInput('rows', 3);
    fixture.detectChanges();

    const hostEl: HTMLElement = fixture.nativeElement;
    expect(component.rowIndexes()).toEqual([0, 1, 2]);
    expect(hostEl.querySelectorAll('.lg\\:grid-cols-3 > div').length).toBe(3);
  });

  it('deve renderizar a variante section para placeholders de viewport defer', () => {
    fixture.componentRef.setInput('variant', 'section');
    fixture.detectChanges();

    const hostEl: HTMLElement = fixture.nativeElement;
    expect(hostEl.querySelector('.space-y-4')).not.toBeNull();
  });

  it('deve limitar rows e columns a pelo menos 1 item quando informados valores menores que 1', () => {
    fixture.componentRef.setInput('rows', 0);
    fixture.componentRef.setInput('columns', -2);
    fixture.detectChanges();

    expect(component.rowIndexes()).toEqual([0]);
    expect(component.columnIndexes()).toEqual([0]);
  });
});
