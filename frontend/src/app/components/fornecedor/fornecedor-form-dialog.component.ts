import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, ValidatorFn, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { FornecedorService } from '../../services/fornecedor.service';
import { CepService } from '../../services/cep.service';
import { Fornecedor, FornecedorRequest, FornecedorUpdateRequest } from '../../models/fornecedor.model';
import { MascaraDirective } from '../../shared/mascara/mascara.directive';
import { somenteDigitos } from '../../shared/mascara/mascara';
import { aplicarErrosDoServidor } from '../../shared/erros/erros-servidor';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';
import { cepValidator, cpfCnpjValidator, dataNaoFuturaValidator, mensagemDeValidacao } from '../../shared/validadores/validadores';

export interface FornecedorDialogData {
  fornecedor: Fornecedor | null;
}

interface FornecedorFormValor {
  nome: string;
  cpfCnpj: string;
  rg: string;
  dataNascimento: string;
  email: string;
  cep: string;
}

function vazioParaNulo(valor: string): string | null {
  const limpo = valor.trim();
  return limpo === '' ? null : limpo;
}

@Component({
  selector: 'app-fornecedor-form-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatProgressBarModule,
    MascaraDirective
  ],
  templateUrl: './fornecedor-form-dialog.component.html',
  styleUrl: './fornecedor-form-dialog.component.css'
})
export class FornecedorFormDialogComponent {

  private readonly dialogRef = inject<MatDialogRef<FornecedorFormDialogComponent, boolean>>(MatDialogRef);
  private readonly dados = inject<FornecedorDialogData>(MAT_DIALOG_DATA);
  private readonly fornecedorService = inject(FornecedorService);
  private readonly cepService = inject(CepService);
  private readonly notificacao = inject(NotificacaoService);

  readonly fornecedor = this.dados.fornecedor;
  readonly editando = this.fornecedor !== null;
  readonly mensagemDe = mensagemDeValidacao;

  private readonly extrasRg: ValidatorFn[] = [Validators.maxLength(255)];
  private readonly extrasNascimento: ValidatorFn[] = [dataNaoFuturaValidator];

  readonly form = inject(FormBuilder).nonNullable.group({
    nome: [this.fornecedor?.nome ?? '', [Validators.required, Validators.maxLength(255)]],
    cpfCnpj: [this.fornecedor?.cpfCnpj ?? '', [Validators.required, cpfCnpjValidator]],
    rg: [this.fornecedor?.rg ?? '', [Validators.maxLength(255)]],
    dataNascimento: [this.fornecedor?.dataNascimento ?? '', [dataNaoFuturaValidator]],
    email: [this.fornecedor?.email ?? '', [Validators.required, Validators.email, Validators.maxLength(255)]],
    cep: [this.fornecedor?.cep ?? '', [Validators.required, cepValidator]]
  });

  readonly cepInfo = signal('');
  readonly salvando = signal(false);

  constructor() {
    if (this.editando) {
      this.form.controls.cpfCnpj.disable();
    }
    this.form.controls.cpfCnpj.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe(() => this.atualizarObrigatoriosDePessoaFisica());
    this.atualizarObrigatoriosDePessoaFisica();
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
    const operacao = this.fornecedor
      ? this.fornecedorService.atualizar(this.fornecedor.id, this.paraAtualizacao(valores))
      : this.fornecedorService.criar(this.paraCriacao(valores));

    this.salvando.set(true);
    operacao.subscribe({
      next: () => {
        this.notificacao.sucesso(this.fornecedor ? 'Fornecedor atualizado.' : 'Fornecedor cadastrado.');
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.salvando.set(false);
        this.notificacao.erro(aplicarErrosDoServidor(this.form, err, 'Não foi possível salvar o fornecedor.'));
      }
    });
  }

  private atualizarObrigatoriosDePessoaFisica(): void {
    const pessoaFisica = somenteDigitos(this.form.controls.cpfCnpj.value).length === 11;
    const { rg, dataNascimento } = this.form.controls;

    rg.setValidators(pessoaFisica ? [Validators.required, ...this.extrasRg] : this.extrasRg);
    dataNascimento.setValidators(pessoaFisica ? [Validators.required, ...this.extrasNascimento] : this.extrasNascimento);
    rg.updateValueAndValidity({ emitEvent: false });
    dataNascimento.updateValueAndValidity({ emitEvent: false });
  }

  private paraCriacao(v: FornecedorFormValor): FornecedorRequest {
    return {
      nome: v.nome.trim(),
      cpfCnpj: v.cpfCnpj,
      rg: vazioParaNulo(v.rg),
      dataNascimento: vazioParaNulo(v.dataNascimento),
      email: v.email.trim(),
      cep: v.cep
    };
  }

  private paraAtualizacao(v: FornecedorFormValor): FornecedorUpdateRequest {
    return {
      nome: v.nome.trim(),
      rg: vazioParaNulo(v.rg),
      dataNascimento: vazioParaNulo(v.dataNascimento),
      email: v.email.trim(),
      cep: v.cep
    };
  }
}
