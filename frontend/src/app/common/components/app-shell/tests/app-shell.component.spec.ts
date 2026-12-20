import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NavigationEnd, Router, provideRouter } from '@angular/router';
import { Subject } from 'rxjs';
import { AppShellComponent } from '../app-shell.component';
import { routes } from '../../../../app.routes';
import { AuthService } from '../../../../auth/services/auth.service';
import { User } from '../../../../user/models/user.model';

describe('AppShellComponent', () => {
  let component: AppShellComponent;
  let fixture: ComponentFixture<AppShellComponent>;
  let router: Router;
  let authServiceMock: {
    currentUser: jest.Mock;
    isAdmin: jest.Mock;
    isProfessor: jest.Mock;
    isStudent: jest.Mock;
    logout: jest.Mock;
  };

  const mockAdmin: User = {
    id: 'user-1',
    fullName: 'Matheus Araujo',
    email: 'matheus.araujo@academico.ufs.br',
    role: 'ADMIN',
    isActive: true,
    mustChangePassword: false,
    createdAt: '2026-09-14T00:00:00Z',
  };

  beforeEach(async () => {
    localStorage.clear();
    authServiceMock = {
      currentUser: jest.fn().mockReturnValue(mockAdmin),
      isAdmin: jest.fn().mockReturnValue(true),
      isProfessor: jest.fn().mockReturnValue(false),
      isStudent: jest.fn().mockReturnValue(false),
      logout: jest.fn(),
    };

    await TestBed.configureTestingModule({
      imports: [AppShellComponent],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: authServiceMock },
      ],
    }).compileComponents();

    router = TestBed.inject(Router);
    fixture = TestBed.createComponent(AppShellComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    localStorage.clear();
  });

  it('deve alternar estado de colapso da sidebar desktop e persistir no localStorage', () => {
    expect(component.isCollapsed()).toBe(false);

    component.toggleCollapse();
    expect(component.isCollapsed()).toBe(true);
    expect(localStorage.getItem('sigea_sidebar_collapsed')).toBe('true');

    component.toggleCollapse();
    expect(component.isCollapsed()).toBe(false);
    expect(localStorage.getItem('sigea_sidebar_collapsed')).toBe('false');
  });

  it('deve extrair iniciais do usuário corretamente', () => {
    expect(component.userInitials()).toBe('MA');

    authServiceMock.currentUser.mockReturnValue({ ...mockAdmin, fullName: 'Gilton' });
    expect(component.userInitials()).toBe('G');

    authServiceMock.currentUser.mockReturnValue(null);
    expect(component.userInitials()).toBe('U');
  });

  it('deve retornar classes de badge de acordo com o perfil', () => {
    authServiceMock.currentUser.mockReturnValue({ ...mockAdmin, role: 'ADMIN' });
    expect(component.getRoleBadgeClasses()).toContain('purple');

    authServiceMock.currentUser.mockReturnValue({ ...mockAdmin, role: 'PROFESSOR' });
    expect(component.getRoleBadgeClasses()).toContain('blue');

    authServiceMock.currentUser.mockReturnValue({ ...mockAdmin, role: 'STUDENT' });
    expect(component.getRoleBadgeClasses()).toContain('emerald');

    authServiceMock.currentUser.mockReturnValue(null);
    expect(component.getRoleBadgeClasses()).toContain('slate');
  });

  it('deve abrir modal de logout fechando o drawer mobile e confirmar logout', () => {
    expect(component.showLogoutDialog()).toBe(false);
    component.toggleMobileMenu();
    expect(component.isMobileMenuOpen()).toBe(true);

    component.openLogoutDialog();
    expect(component.showLogoutDialog()).toBe(true);
    expect(component.isMobileMenuOpen()).toBe(false);

    component.onLogoutConfirm();
    expect(component.showLogoutDialog()).toBe(false);
    expect(authServiceMock.logout).toHaveBeenCalled();
  });

  it('deve alternar a renderização da sidebar entre expandido e colapsado em desktop (>= lg)', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    expect(component.isCollapsed()).toBe(false);
    expect(compiled.textContent).toContain('UFS • DCOMP • DEN');
    expect(compiled.textContent).toContain('Matheus Araujo');

    component.toggleCollapse();
    fixture.detectChanges();

    expect(component.isCollapsed()).toBe(true);
    expect(component.isCompactSidebar()).toBe(true);

    const sidebar = compiled.querySelector('aside');
    expect(sidebar?.classList.contains('lg:w-20')).toBe(true);

    const mainWrapper = compiled.querySelector('header')?.parentElement;
    expect(mainWrapper?.classList.contains('pl-0')).toBe(true);
    expect(mainWrapper?.classList.contains('lg:pl-20')).toBe(true);

    const footerLogoutBtn = sidebar?.querySelector('button[title="Encerrar sessão"]');
    expect(footerLogoutBtn).toBeTruthy();
  });

  it('deve abrir e fechar o drawer off-canvas mobile com backdrop, aria-expanded e Escape', () => {
    const compiled = fixture.nativeElement as HTMLElement;
    const menuBtn = compiled.querySelector('button[aria-controls="sigea-sidebar"]') as HTMLButtonElement;
    expect(menuBtn).toBeTruthy();
    expect(menuBtn.getAttribute('aria-expanded')).toBe('false');

    // Escape com drawer fechado não deve alterar estado
    component.onEscapeKey();
    expect(component.isMobileMenuOpen()).toBe(false);

    // Abrir drawer via clique
    menuBtn.click();
    fixture.detectChanges();

    expect(component.isMobileMenuOpen()).toBe(true);
    expect(menuBtn.getAttribute('aria-expanded')).toBe('true');
    const sidebar = compiled.querySelector('aside');
    expect(sidebar?.classList.contains('translate-x-0')).toBe(true);

    // Mesmo se desktop estava colapsado, drawer mobile exibe rótulos completos
    component.toggleCollapse();
    fixture.detectChanges();
    expect(component.isCompactSidebar()).toBe(false);
    expect(compiled.textContent).toContain('UFS • DCOMP • DEN');

    // Fechar ao clicar no backdrop
    const backdrop = compiled.querySelector('div[aria-hidden="true"]') as HTMLElement;
    expect(backdrop).toBeTruthy();
    backdrop.click();
    fixture.detectChanges();
    expect(component.isMobileMenuOpen()).toBe(false);

    // Reabrir e fechar pressionando Escape
    component.toggleMobileMenu();
    fixture.detectChanges();
    expect(component.isMobileMenuOpen()).toBe(true);

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    fixture.detectChanges();
    expect(component.isMobileMenuOpen()).toBe(false);
  });

  it('deve fechar o drawer off-canvas automaticamente ao concluir navegação de rota', () => {
    component.toggleMobileMenu();
    expect(component.isMobileMenuOpen()).toBe(true);

    const eventsSubject = (router as unknown as { events: Subject<unknown> }).events;
    eventsSubject.next(new NavigationEnd(1, '/gtt/modules', '/gtt/modules'));

    expect(component.isMobileMenuOpen()).toBe(false);
  });

  it('deve restringir menu Pesquisa SUS (/admin/sus) exclusivamente a ADMIN e exibir Avaliação SUS (/sus/evaluation) para PROFESSOR e STUDENT', () => {
    const compiled = fixture.nativeElement as HTMLElement;

    // ADMIN vê Pesquisa SUS (/admin/sus) e não vê Avaliação SUS
    expect(compiled.querySelector('a[href="/admin/sus"]')).toBeTruthy();
    expect(compiled.querySelector('a[href="/sus/evaluation"]')).toBeNull();

    // PROFESSOR não vê Pesquisa SUS (/admin/sus) e vê Avaliação SUS (/sus/evaluation)
    authServiceMock.isAdmin.mockReturnValue(false);
    authServiceMock.isProfessor.mockReturnValue(true);
    authServiceMock.isStudent.mockReturnValue(false);
    authServiceMock.currentUser.mockReturnValue({ ...mockAdmin, role: 'PROFESSOR' });
    fixture.detectChanges();

    expect(compiled.querySelector('a[href="/admin/sus"]')).toBeNull();
    expect(compiled.querySelector('a[href="/sus/evaluation"]')).toBeTruthy();

    // STUDENT não vê Pesquisa SUS (/admin/sus) e vê Avaliação SUS (/sus/evaluation)
    authServiceMock.isProfessor.mockReturnValue(false);
    authServiceMock.isStudent.mockReturnValue(true);
    authServiceMock.currentUser.mockReturnValue({ ...mockAdmin, role: 'STUDENT' });
    fixture.detectChanges();

    expect(compiled.querySelector('a[href="/admin/sus"]')).toBeNull();
    expect(compiled.querySelector('a[href="/sus/evaluation"]')).toBeTruthy();

    // Rota /admin/sus aceita exclusivamente ADMIN no roleGuard
    const shellRoute = routes.find((r) => r.path === '');
    const adminSusRoute = shellRoute?.children?.find((c) => c.path === 'admin/sus');
    expect(adminSusRoute?.data?.['roles']).toEqual(['ADMIN']);
  });
});
