import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatChipsModule } from '@angular/material/chips';
import { MatAutocompleteModule, MatAutocompleteSelectedEvent } from '@angular/material/autocomplete';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { EmpresaService } from '../../services/empresa.service';
import { FornecedorService } from '../../services/fornecedor.service';
import { CepService } from '../../services/cep.service';
import { Empresa } from '../../models/empresa.model';
import { Fornecedor, FornecedorResumo } from '../../models/fornecedor.model';
import { mensagemDeErro } from '../../models/problem-detail.model';
import { DocumentoPipe } from '../../pipes/documento.pipe';
import { MascaraDirective } from '../../shared/mascara/mascara.directive';
import { pesquisaCorresponde } from '../../shared/busca/busca';
import { somenteDigitos } from '../../shared/mascara/mascara';
import { aplicarErrosDoServidor } from '../../shared/erros/erros-servidor';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';
import { cepValidator, cnpjValidator, mensagemDeValidacao } from '../../shared/validadores/validadores';

export interface EmpresaDialogData {
  empresa: Empresa | null;
}

@Component({
  selector: 'app-empresa-form-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatChipsModule,
    MatAutocompleteModule,
    MatIconModule,
    MatProgressBarModule,
    DocumentoPipe,
    MascaraDirective
  ],
  templateUrl: './empresa-form-dialog.component.html',
  styleUrl: './empresa-form-dialog.component.css'
})
export class EmpresaFormDialogComponent {

  private readonly dialogRef = inject<MatDialogRef<EmpresaFormDialogComponent, boolean>>(MatDialogRef);
  private readonly dados = inject<EmpresaDialogData>(MAT_DIALOG_DATA);
  private readonly empresaService = inject(EmpresaService);
  private readonly fornecedorService = inject(FornecedorService);
  private readonly cepService = inject(CepService);
  private readonly notificacao = inject(NotificacaoService);

  readonly empresa = this.dados.empresa;
  readonly editando = this.empresa !== null;
  readonly mensagemDe = mensagemDeValidacao;

  readonly form = inject(FormBuilder).nonNullable.group({
    cnpj: [this.empresa?.cnpj ?? '', [Validators.required, cnpjValidator]],
    nomeFantasia: [this.empresa?.nomeFantasia ?? '', [Validators.required, Validators.maxLength(255)]],
    cep: [this.empresa?.cep ?? '', [Validators.required, cepValidator]]
  });

  readonly selecionados = signal<FornecedorResumo[]>(this.empresa?.fornecedores ?? []);
  readonly fornecedores = signal<Fornecedor[]>([]);
  readonly busca = new FormControl('', { nonNullable: true });
  private readonly termo = toSignal(this.busca.valueChanges, { initialValue: '' });
  readonly sugestoes = computed(() => {
    const termo = this.termo();
    const jaSelecionados = new Set(this.selecionados().map(f => f.id));
    return this.fornecedores().filter(f => !jaSelecionados.has(f.id) && pesquisaCorresponde(f.nome, f.cpfCnpj, termo));
  });

  readonly cepInfo = signal('');
  readonly salvando = signal(false);

  constructor() {
    if (this.editando) {
      this.form.controls.cnpj.disable();
    }
    this.fornecedorService.listarTodos().subscribe({
      next: lista => this.fornecedores.set(lista),
      error: (err: unknown) => this.notificacao.erro(mensagemDeErro(err, 'Não foi possível carregar os fornecedores.'))
    });
  }

  selecionar(evento: MatAutocompleteSelectedEvent): void {
    const fornecedor = evento.option.value as Fornecedor;
    this.selecionados.update(lista => [...lista, { id: fornecedor.id, nome: fornecedor.nome, cpfCnpj: fornecedor.cpfCnpj }]);
    this.busca.setValue('');
  }

  remover(fornecedor: FornecedorResumo): void {
    this.selecionados.update(lista => lista.filter(f => f.id !== fornecedor.id));
  }

  validarCep(): void {
    this.cepInfo.set('');
    const cep = this.form.controls.cep;
    const digitos = somenteDigitos(cep.value);
    if (digitos.length !== 8) return;

    this.cepService.consultar(digitos).subscribe({
      next: local => this.cepInfo.set(`${local.cidade}/${local.uf}`),
      error: (err: unknown) => cep.setErrors({
        viacep: err instanceof Error ? err.message : 'Não foi possível validar o CEP agora.'
      })
    });
  }

  salvar(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;

    const valores = this.form.getRawValue();
    const fornecedorIds = this.selecionados().map(f => f.id);
    const operacao = this.empresa
      ? this.empresaService.atualizar(this.empresa.id, { nomeFantasia: valores.nomeFantasia, cep: valores.cep, fornecedorIds })
      : this.empresaService.criar({ cnpj: valores.cnpj, nomeFantasia: valores.nomeFantasia, cep: valores.cep, fornecedorIds });

    this.salvando.set(true);
    operacao.subscribe({
      next: () => {
        this.notificacao.sucesso(this.empresa ? 'Empresa atualizada.' : 'Empresa cadastrada.');
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.salvando.set(false);
        this.notificacao.erro(aplicarErrosDoServidor(this.form, err, 'Não foi possível salvar a empresa.'));
      }
    });
  }
}
