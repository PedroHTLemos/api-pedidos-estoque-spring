import { Component, inject, signal } from '@angular/core';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { FornecedorService } from '../../services/fornecedor.service';
import { ProdutoService } from '../../services/produto.service';
import { Produto } from '../../models/produto.model';
import { Fornecedor } from '../../models/fornecedor.model';
import { DocumentoPipe } from '../../pipes/documento.pipe';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';
import { aplicarErrosDoServidor } from '../../shared/erros/erros-servidor';
import { mensagemDeValidacao } from '../../shared/validadores/validadores';

export interface ProdutoDialogData {
  produto: Produto | null;
}

@Component({
  selector: 'app-produto-form-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatSlideToggleModule,
    MatProgressBarModule,
    DocumentoPipe
  ],
  templateUrl: './produto-form-dialog.component.html',
  styleUrl: './produto-form-dialog.component.css'
})
export class ProdutoFormDialogComponent {

  private readonly dialogRef = inject<MatDialogRef<ProdutoFormDialogComponent, boolean>>(MatDialogRef);
  private readonly dados = inject<ProdutoDialogData>(MAT_DIALOG_DATA);
  private readonly produtoService = inject(ProdutoService);
  private readonly fornecedorService = inject(FornecedorService);
  private readonly notificacao = inject(NotificacaoService);

  readonly produto = this.dados.produto;
  readonly editando = this.produto !== null;
  readonly mensagemDe = mensagemDeValidacao;

  readonly form = inject(FormBuilder).nonNullable.group({
    sku: [this.produto?.sku ?? '', [Validators.required, Validators.maxLength(50)]],
    nome: [this.produto?.nome ?? '', [Validators.required, Validators.maxLength(255)]],
    preco: new FormControl<number | null>(this.produto?.preco ?? null, [Validators.required, Validators.min(0)]),
    fornecedorId: new FormControl<number | null>(this.produto?.fornecedor.id ?? null, Validators.required),
    ativo: [this.produto?.ativo ?? true]
  });

  readonly fornecedores = signal<Fornecedor[]>([]);
  readonly salvando = signal(false);

  constructor() {
    if (this.editando) {
      this.form.controls.sku.disable();
      this.form.controls.fornecedorId.disable();
    }
    this.fornecedorService.listarTodos().subscribe({
      next: lista => this.fornecedores.set(lista),
      error: () => this.notificacao.erro('Não foi possível carregar os fornecedores.')
    });
  }

  salvar(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;

    const valores = this.form.getRawValue();
    const preco = valores.preco ?? 0;
    const operacao = this.produto
      ? this.produtoService.atualizar(this.produto.id, { nome: valores.nome.trim(), preco, ativo: valores.ativo })
      : this.produtoService.criar({
          sku: valores.sku.trim(),
          nome: valores.nome.trim(),
          preco,
          fornecedorId: valores.fornecedorId ?? 0
        });

    this.salvando.set(true);
    operacao.subscribe({
      next: () => {
        this.notificacao.sucesso(this.produto ? 'Produto atualizado.' : 'Produto cadastrado.');
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.salvando.set(false);
        this.notificacao.erro(aplicarErrosDoServidor(this.form, err, 'Não foi possível salvar o produto.'));
      }
    });
  }
}
