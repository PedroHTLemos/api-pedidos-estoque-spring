import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatAutocompleteModule, MatAutocompleteSelectedEvent } from '@angular/material/autocomplete';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatListModule } from '@angular/material/list';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { finalize } from 'rxjs';
import { EmpresaService } from '../../services/empresa.service';
import { FornecedorService } from '../../services/fornecedor.service';
import { Empresa } from '../../models/empresa.model';
import { Fornecedor } from '../../models/fornecedor.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { DocumentoPipe } from '../../pipes/documento.pipe';
import { PageHeaderComponent } from '../../shared/page-header/page-header.component';
import { EmptyStateComponent } from '../../shared/empty-state/empty-state.component';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';
import { pesquisaCorresponde } from '../../shared/busca/busca';

@Component({
  selector: 'app-empresa-fornecedor',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatAutocompleteModule,
    MatFormFieldModule,
    MatInputModule,
    MatListModule,
    MatIconModule,
    MatButtonModule,
    MatProgressBarModule,
    DocumentoPipe,
    PageHeaderComponent,
    EmptyStateComponent
  ],
  templateUrl: './empresa-fornecedor.component.html',
  styleUrl: './empresa-fornecedor.component.css'
})
export class EmpresaFornecedorComponent implements OnInit {

  private readonly empresaService = inject(EmpresaService);
  private readonly fornecedorService = inject(FornecedorService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly destroyRef = inject(DestroyRef);

  readonly empresas = signal<Empresa[]>([]);
  readonly fornecedores = signal<Fornecedor[]>([]);
  readonly carregandoEmpresas = signal(false);
  readonly carregandoFornecedores = signal(false);

  readonly buscaEmpresa = new FormControl<string | Empresa>('', { nonNullable: true });
  readonly buscaFornecedor = new FormControl<string | Fornecedor>('', { nonNullable: true });
  readonly empresaSelecionada = signal<Empresa | null>(null);
  readonly fornecedorSelecionado = signal<Fornecedor | null>(null);

  private readonly termoEmpresa = toSignal(this.buscaEmpresa.valueChanges, { initialValue: '' as string | Empresa });
  private readonly termoFornecedor = toSignal(this.buscaFornecedor.valueChanges, { initialValue: '' as string | Fornecedor });

  readonly opcoesEmpresas = computed(() => {
    const termo = this.textoDe(this.termoEmpresa());
    return this.empresas().filter(e => pesquisaCorresponde(e.nomeFantasia, e.cnpj, termo));
  });

  readonly opcoesFornecedores = computed(() => {
    const termo = this.textoDe(this.termoFornecedor());
    return this.fornecedores().filter(f => pesquisaCorresponde(f.nome, f.cpfCnpj, termo));
  });

  readonly fornecedoresDaEmpresa = computed(() => this.empresaSelecionada()?.fornecedores ?? []);
  readonly empresasDoFornecedor = computed(() => this.fornecedorSelecionado()?.empresas ?? []);

  readonly nomeEmpresa = (valor: Empresa | string | null): string => this.textoDe(valor ?? '');
  readonly nomeFornecedor = (valor: Fornecedor | string | null): string => this.textoDe(valor ?? '');

  constructor() {
    this.buscaEmpresa.valueChanges.pipe(takeUntilDestroyed()).subscribe(valor => {
      if (typeof valor === 'string') this.empresaSelecionada.set(null);
    });
    this.buscaFornecedor.valueChanges.pipe(takeUntilDestroyed()).subscribe(valor => {
      if (typeof valor === 'string') this.fornecedorSelecionado.set(null);
    });
  }

  ngOnInit(): void {
    this.carregarEmpresas();
    this.carregarFornecedores();
  }

  selecionarEmpresa(evento: MatAutocompleteSelectedEvent): void {
    this.empresaSelecionada.set(evento.option.value as Empresa);
  }

  selecionarFornecedor(evento: MatAutocompleteSelectedEvent): void {
    this.fornecedorSelecionado.set(evento.option.value as Fornecedor);
  }

  private carregarEmpresas(): void {
    this.carregandoEmpresas.set(true);
    this.empresaService.listarTodas().pipe(
      finalize(() => this.carregandoEmpresas.set(false)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: lista => this.empresas.set(lista),
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível carregar as empresas.'))
    });
  }

  private carregarFornecedores(): void {
    this.carregandoFornecedores.set(true);
    this.fornecedorService.listarTodos().pipe(
      finalize(() => this.carregandoFornecedores.set(false)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: lista => this.fornecedores.set(lista),
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível carregar os fornecedores.'))
    });
  }

  private textoDe(valor: string | Empresa | Fornecedor): string {
    if (typeof valor === 'string') return valor;
    return 'nomeFantasia' in valor ? valor.nomeFantasia : valor.nome;
  }
}
