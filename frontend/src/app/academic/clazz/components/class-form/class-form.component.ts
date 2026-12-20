/**
 * @file class-form.component.ts
 * @description Página dedicada para cadastro e edição de Turmas Acadêmicas (Padrão UFS: "Nome da Matéria - Turma - Período").
 * @module ClassFormComponent
 */

import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AcademicClassService } from '../../services/academic-class.service';
import { UserService } from '../../../../user/services/user.service';
import { ToastService } from '../../../../common/services/toast.service';
import { User } from '../../../../user/models/user.model';
import { PageHeaderComponent } from '../../../../common/components/page-header/page-header.component';
import { FormActionsFooterComponent } from '../../../../common/components/form-actions-footer/form-actions-footer.component';
import { SkeletonLoaderComponent } from '../../../../common/components/skeleton-loader/skeleton-loader.component';

/**
 * Página dedicada para cadastro, edição e matrícula de estudantes em Turmas Acadêmicas.
 */
@Component({
  selector: 'app-class-form',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
    PageHeaderComponent,
    FormActionsFooterComponent,
    SkeletonLoaderComponent,
  ],
  templateUrl: './class-form.component.html',
})
export class ClassFormComponent implements OnInit {
  /** Fábrica de formulários reativos */
  private readonly fb = inject(FormBuilder);
  /** Rota ativa para leitura do parâmetro `:id` */
  private readonly route = inject(ActivatedRoute);
  /** Roteador Angular */
  private readonly router = inject(Router);
  /** Serviço de turmas */
  private readonly classService = inject(AcademicClassService);
  /** Serviço de usuários */
  private readonly userService = inject(UserService);
  /** Serviço de notificações Toast */
  private readonly toast = inject(ToastService);

  /** ID da turma em edição (`null` para cadastro) */
  readonly classId = signal<string | null>(null);
  /** Identifica se o formulário está no modo de edição */
  readonly isEditMode = computed<boolean>(() => this.classId() !== null);
  /** Docentes ativos para seleção */
  readonly professors = signal<User[]>([]);
  /** Estudantes ativos disponíveis para matrícula */
  readonly students = signal<User[]>([]);
  /** Termo de busca local na lista de estudantes */
  readonly studentSearch = signal<string>('');
  /** Lista de estudantes filtrada localmente por nome, e-mail ou matrícula */
  readonly filteredStudents = computed<User[]>(() => {
    const q = this.studentSearch().toLowerCase().trim();
    if (!q) return this.students();
    return this.students().filter(
      (s) =>
        s.fullName.toLowerCase().includes(q) ||
        s.email.toLowerCase().includes(q) ||
        (s.registrationNumber || '').toLowerCase().includes(q)
    );
  });
  /** IDs dos estudantes selecionados na turma */
  readonly selectedStudentIds = signal<string[]>([]);
  /** Indicador de carregamento inicial em modo edição */
  readonly isLoading = signal<boolean>(false);
  /** Indicador de salvamento em andamento */
  readonly isSaving = signal<boolean>(false);

  /** Formulário reativo de dados da turma */
  form: FormGroup = this.fb.group({
    subjectName: ['', [Validators.required, Validators.maxLength(120)]],
    classCode: ['', [Validators.required, Validators.maxLength(20)]],
    academicPeriod: ['', [Validators.required, Validators.maxLength(10)]],
    professorId: ['', [Validators.required]],
  });

  /**
   * Inicializa a página carregando docentes/estudantes e, se houver `:id`, os detalhes da turma.
   */
  ngOnInit(): void {
    this.loadUsers();
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.classId.set(id);
      this.loadClassDetail(id);
    }
  }

  /**
   * Carrega as listas de docentes e estudantes ativos.
   */
  loadUsers(): void {
    this.userService.listUsers(undefined, 'PROFESSOR', true, 0, 100).subscribe({
      next: (res) => this.professors.set(res.data.content),
    });
    this.userService.listUsers(undefined, 'STUDENT', true, 0, 100).subscribe({
      next: (res) => this.students.set(res.data.content),
    });
  }

  /**
   * Carrega os dados da turma para edição e pré-seleciona docente e estudantes matriculados.
   *
   * @param id UUID da turma
   */
  loadClassDetail(id: string): void {
    this.isLoading.set(true);
    this.classService.getClassById(id).subscribe({
      next: (res) => {
        const c = res.data;
        this.form.patchValue({
          subjectName: c.subjectName,
          classCode: c.classCode,
          academicPeriod: c.academicPeriod,
          professorId: c.professorId,
        });
        this.selectedStudentIds.set(c.students.map((s) => s.id));
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.toast.error('Erro', 'Não foi possível carregar os detalhes da turma.');
        void this.router.navigate(['/academic/classes']);
      },
    });
  }

  /**
   * Verifica se determinado estudante está selecionado na lista de matrículas.
   *
   * @param id UUID do estudante
   * @returns true se selecionado
   */
  isStudentSelected(id: string): boolean {
    return this.selectedStudentIds().includes(id);
  }

  /**
   * Alterna a seleção de matrícula de um estudante.
   *
   * @param id UUID do estudante
   */
  toggleStudent(id: string): void {
    const current = this.selectedStudentIds();
    if (current.includes(id)) {
      this.selectedStudentIds.set(current.filter((sId) => sId !== id));
    } else {
      this.selectedStudentIds.set([...current, id]);
    }
  }

  /**
   * Gera uma prévia do nome formatado canônico institucional.
   *
   * @returns String formatada no padrão UFS
   */
  previewFormattedName(): string {
    const s = this.form.get('subjectName')?.value || 'Disciplina';
    const c = (this.form.get('classCode')?.value || 'Turma').toUpperCase();
    const p = this.form.get('academicPeriod')?.value || 'Período';
    return `${s} - ${c} - ${p}`;
  }

  /**
   * Submete os dados para criação ou atualização de turma acadêmica.
   */
  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSaving.set(true);
    const val = this.form.value;
    const id = this.classId();

    if (id) {
      this.classService
        .updateClass(id, {
          subjectName: val.subjectName,
          classCode: val.classCode,
          academicPeriod: val.academicPeriod,
          professorId: val.professorId,
          studentIds: this.selectedStudentIds(),
        })
        .subscribe({
          next: () => {
            this.isSaving.set(false);
            this.toast.success('Sucesso', 'Turma acadêmica atualizada com sucesso!');
            void this.router.navigate(['/academic/classes']);
          },
          error: (err) => {
            this.isSaving.set(false);
            this.toast.error('Erro', err?.error?.message || 'Erro ao atualizar turma.');
          },
        });
    } else {
      this.classService
        .createClass({
          subjectName: val.subjectName,
          classCode: val.classCode,
          academicPeriod: val.academicPeriod,
          professorId: val.professorId,
          studentIds: this.selectedStudentIds(),
        })
        .subscribe({
          next: () => {
            this.isSaving.set(false);
            this.toast.success('Sucesso', 'Turma acadêmica criada com sucesso!');
            void this.router.navigate(['/academic/classes']);
          },
          error: (err) => {
            this.isSaving.set(false);
            this.toast.error('Erro', err?.error?.message || 'Erro ao criar turma.');
          },
        });
    }
  }

  /**
   * Cancela a operação e retorna à listagem de turmas.
   */
  onCancel(): void {
    void this.router.navigate(['/academic/classes']);
  }
}
