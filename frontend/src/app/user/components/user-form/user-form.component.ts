import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { UserService } from '../../services/user.service';
import { ToastService } from '../../../common/services/toast.service';
import { UserRole } from '../../models/user.model';
import { ufsEmailValidator } from '../../../common/validators/ufs-email.validator';
import { PageHeaderComponent } from '../../../common/components/page-header/page-header.component';
import { FormActionsFooterComponent } from '../../../common/components/form-actions-footer/form-actions-footer.component';
import { SkeletonLoaderComponent } from '../../../common/components/skeleton-loader/skeleton-loader.component';

/**
 * Página dedicada para cadastro e alteração cadastral de usuários no SIGEA.
 *
 * Aplica regra de negócio institucional: campo 'matrícula' é visível e obrigatório
 * estritamente para o perfil STUDENT, sendo omitido e persistido como null para ADMIN e PROFESSOR.
 */
@Component({
  selector: 'app-user-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    PageHeaderComponent,
    FormActionsFooterComponent,
    SkeletonLoaderComponent,
  ],
  templateUrl: './user-form.component.html',
})
export class UserFormComponent implements OnInit {
  /** Construtor reativo de formulários */
  private readonly fb = inject(FormBuilder);
  /** Rota ativa para leitura do parâmetro `:id` */
  private readonly route = inject(ActivatedRoute);
  /** Roteador Angular para navegação */
  private readonly router = inject(Router);
  /** Serviço de gestão de usuários */
  private readonly userService = inject(UserService);
  /** Serviço de notificações visuais */
  private readonly toastService = inject(ToastService);

  /** Identificador do usuário em edição (`null` para criação) */
  readonly userId = signal<string | null>(null);
  /** Indica se a página está em modo de edição */
  readonly isEditing = computed<boolean>(() => this.userId() !== null);
  /** Indica carregamento inicial em modo edição */
  readonly isLoading = signal<boolean>(false);
  /** Signal reativo indicando persistência assíncrona em andamento */
  readonly isSaving = signal<boolean>(false);
  /** Signal contendo a senha provisória gerada pelo backend após criação de novo usuário */
  readonly createdPassword = signal<string | null>(null);
  /** Signal indicando se a senha provisória foi copiada para o clipboard */
  readonly copied = signal<boolean>(false);

  /**
   * Formulário reativo para validação dos dados de usuário.
   */
  readonly form = this.fb.group({
    fullName: ['', [Validators.required, Validators.minLength(3)]],
    email: ['', [Validators.required, ufsEmailValidator()]],
    role: ['STUDENT' as UserRole, [Validators.required]],
    registrationNumber: ['', [Validators.required, Validators.minLength(2)]],
  });

  /** Construtor: inicializa ouvintes de alteração de papel RBAC para regras de matrícula */
  constructor() {
    this.form.get('role')?.valueChanges.pipe(takeUntilDestroyed()).subscribe((role) => {
      this.updateRegistrationValidation(role);
    });
    this.updateRegistrationValidation('STUDENT');
  }

  /**
   * Inicializa a página verificando `:id` na rota e carregando o usuário quando em edição.
   */
  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.userId.set(id);
      this.loadUser(id);
    }
  }

  /**
   * Carrega os dados cadastrais do usuário pelo identificador da rota.
   *
   * @param id UUID do usuário
   */
  loadUser(id: string): void {
    this.isLoading.set(true);
    this.userService.getUserById(id).subscribe({
      next: (res) => {
        const current = res.data;
        this.form.patchValue({
          fullName: current.fullName,
          email: current.email,
          role: current.role,
          registrationNumber: current.registrationNumber || '',
        });
        this.updateRegistrationValidation(current.role);
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.toastService.error('Erro', 'Não foi possível carregar os dados do usuário.');
        void this.router.navigate(['/users']);
      },
    });
  }

  /**
   * Informa se o perfil STUDENT está selecionado no formulário.
   *
   * @returns Booleano.
   */
  isStudentSelected(): boolean {
    return this.form.get('role')?.value === 'STUDENT';
  }

  /**
   * Verifica se o campo e-mail possui erro de domínio não-institucional.
   *
   * @returns Booleano.
   */
  hasEmailError(): boolean {
    const control = this.form.get('email');
    return !!(control && control.dirty && control.hasError('ufsEmail'));
  }

  /**
   * Atualiza dinamicamente as validações do campo matrícula conforme a regra RBAC do SIGEA.
   *
   * @param role Perfil de usuário selecionado.
   */
  updateRegistrationValidation(role: UserRole | null): void {
    const regControl = this.form.get('registrationNumber');
    if (role === 'STUDENT') {
      regControl?.setValidators([Validators.required, Validators.minLength(2)]);
    } else {
      regControl?.clearValidators();
      regControl?.setValue('');
    }
    regControl?.updateValueAndValidity();
  }

  /**
   * Copia a senha provisória gerada para a área de transferência do sistema operacional.
   *
   * @returns void
   */
  copyPassword(): void {
    const pwd = this.createdPassword();
    if (pwd) {
      navigator.clipboard.writeText(pwd);
      this.copied.set(true);
      this.toastService.info('Copiado', 'Senha provisória copiada para a área de transferência.');
      setTimeout(() => this.copied.set(false), 2500);
    }
  }

  /**
   * Finaliza o fluxo de criação retornando à listagem de usuários.
   *
   * @returns void
   */
  finishCreation(): void {
    this.createdPassword.set(null);
    void this.router.navigate(['/users']);
  }

  /**
   * Reinicia o formulário na própria página para cadastrar outro usuário.
   *
   * @returns void
   */
  createAnother(): void {
    this.createdPassword.set(null);
    this.copied.set(false);
    this.form.reset({
      fullName: '',
      email: '',
      role: 'STUDENT',
      registrationNumber: '',
    });
    this.updateRegistrationValidation('STUDENT');
  }

  /**
   * Cancela a operação e retorna à gestão de usuários.
   *
   * @returns void
   */
  onCancel(): void {
    void this.router.navigate(['/users']);
  }

  /**
   * Submete a criação ou atualização cadastral do usuário.
   *
   * @returns void
   */
  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSaving.set(true);
    const raw = this.form.getRawValue();
    const id = this.userId();

    if (id) {
      this.userService
        .updateUser(id, {
          fullName: raw.fullName!,
          email: raw.email!,
          role: raw.role!,
          registrationNumber: raw.role === 'STUDENT' ? raw.registrationNumber : null,
        })
        .subscribe({
          next: () => {
            this.isSaving.set(false);
            this.toastService.success('Sucesso', 'Usuário atualizado com sucesso.');
            void this.router.navigate(['/users']);
          },
          error: () => this.isSaving.set(false),
        });
    } else {
      this.userService
        .createUser({
          fullName: raw.fullName!,
          email: raw.email!,
          role: raw.role!,
          registrationNumber: raw.role === 'STUDENT' ? raw.registrationNumber : null,
        })
        .subscribe({
          next: (res) => {
            this.isSaving.set(false);
            if (res.data.provisionalPassword) {
              this.createdPassword.set(res.data.provisionalPassword);
              this.toastService.success('Sucesso', 'Usuário cadastrado com senha provisória gerada.');
            } else {
              this.toastService.success('Sucesso', 'Usuário cadastrado com sucesso.');
              void this.router.navigate(['/users']);
            }
          },
          error: () => this.isSaving.set(false),
        });
    }
  }
}
