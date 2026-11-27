import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatCardModule } from '@angular/material/card';
import { filter, finalize, switchMap } from 'rxjs';
import { EmpresaService } from '../../services/empresa.service';
import { Empresa } from '../../models/empresa.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { CepPipe } from '../../pipes/cep.pipe';
import { DocumentoPipe } from '../../pipes/documento.pipe';
import { PageHeaderComponent } from '../../shared/page-header/page-header.component';
import { EmptyStateComponent } from '../../shared/empty-state/empty-state.component';
import { StatusChipComponent } from '../../shared/status-chip/status-chip.component';
import { ConfirmacaoService } from '../../shared/confirmacao/confirmacao.service';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';
import { MascaraDirective } from '../../shared/mascara/mascara.directive';
import { somenteDigitos } from '../../shared/mascara/mascara';
import { EmpresaFormDialogComponent } from './empresa-form-dialog.component';

const TAMANHO_PAGINA = 20;

@Component({
  selector: 'app-empresa',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatTableModule,
    MatPaginatorModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatTooltipModule,
    MatProgressBarModule,
    MatCardModule,
    DocumentoPipe,
    CepPipe,
    PageHeaderComponent,
    EmptyStateComponent,
    StatusChipComponent,
    MascaraDirective
  ],
  templateUrl: './empresa.component.html',
  styleUrl: './empresa.component.css'
})
export class EmpresaComponent implements OnInit {

  private readonly empresaService = inject(EmpresaService);
  private readonly dialog = inject(MatDialog);
  private readonly confirmacao = inject(ConfirmacaoService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly destroyRef = inject(DestroyRef);

  readonly colunas = ['nomeFantasia', 'cnpj', 'cep', 'uf', 'fornecedores', 'acoes'];
  readonly tamanhoPagina = TAMANHO_PAGINA;

  readonly filtroForm = inject(FormBuilder).nonNullable.group({ nome: '', cnpj: '' });
  private readonly filtro = signal({ nome: '', cnpj: '' });

  readonly dados = signal<Empresa[]>([]);
  readonly pagina = signal(0);
  readonly total = signal(0);
  readonly carregando = signal(false);

  ngOnInit(): void {
    this.carregar();
  }

  aplicarFiltro(): void {
    const { nome, cnpj } = this.filtroForm.getRawValue();
    this.filtro.set({ nome: nome.trim(), cnpj: somenteDigitos(cnpj) });
    this.pagina.set(0);
    this.carregar();
  }

  limparFiltro(): void {
    this.filtroForm.setValue({ nome: '', cnpj: '' });
    this.aplicarFiltro();
  }

  onPage(evento: PageEvent): void {
    this.pagina.set(evento.pageIndex);
    this.carregar();
  }

  novo(): void {
    this.abrirFormulario(null);
  }

  editar(empresa: Empresa): void {
    this.abrirFormulario(empresa);
  }

  excluir(empresa: Empresa): void {
    this.confirmacao.confirmar({
      titulo: 'Excluir empresa',
      mensagem: `Excluir "${empresa.nomeFantasia}"? Esta ação não pode ser desfeita.`,
      textoConfirmar: 'Excluir',
      perigo: true
    }).pipe(
      filter(confirmada => confirmada),
      switchMap(() => this.empresaService.excluir(empresa.id))
    ).subscribe({
      next: () => {
        this.notificacao.sucesso('Empresa excluída.');
        if (this.dados().length === 1 && this.pagina() > 0) {
          this.pagina.update(p => p - 1);
        }
        this.carregar();
      },
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível excluir a empresa.'))
    });
  }

  private abrirFormulario(empresa: Empresa | null): void {
    this.dialog.open(EmpresaFormDialogComponent, {
      data: { empresa },
      width: '640px',
      autoFocus: 'first-tabbable'
    }).afterClosed().subscribe(salvou => {
      if (salvou) this.carregar();
    });
  }

  private carregar(): void {
    this.carregando.set(true);
    const filtro = this.filtro();
    this.empresaService.listar(
      { nome: filtro.nome, cnpj: filtro.cnpj },
      { page: this.pagina(), size: TAMANHO_PAGINA, sort: 'nomeFantasia,asc' }
    ).pipe(
      finalize(() => this.carregando.set(false)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: res => {
        this.dados.set(res.conteudo);
        this.pagina.set(res.pagina);
        this.total.set(res.totalElementos);
      },
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível carregar as empresas.'))
    });
  }
}
