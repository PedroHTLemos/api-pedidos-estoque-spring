import { Component, inject, signal } from '@angular/core';
import { FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ProdutoService } from '../../services/produto.service';
import { Produto } from '../../models/produto.model';
import { Movimentacao } from '../../models/movimentacao.model';
import { aplicarErrosDoServidor } from '../../shared/erros/erros-servidor';
import { NotificacaoService } from '../../shared/notificacao/notificacao.service';
import { EstoqueChipComponent } from '../../shared/estoque-chip/estoque-chip.component';
import { mensagemDeValidacao } from '../../shared/validadores/validadores';

export interface ProdutoEntradaDialogData {
  produto: Produto;
}

@Component({
  selector: 'app-produto-entrada-dialog',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatProgressBarModule,
    EstoqueChipComponent
  ],
  templateUrl: './produto-entrada-dialog.component.html',
  styleUrl: './produto-entrada-dialog.component.css'
})
export class ProdutoEntradaDialogComponent {

  private readonly dialogRef = inject<MatDialogRef<ProdutoEntradaDialogComponent, Movimentacao>>(MatDialogRef);
  private readonly dados = inject<ProdutoEntradaDialogData>(MAT_DIALOG_DATA);
  private readonly produtoService = inject(ProdutoService);
  private readonly notificacao = inject(NotificacaoService);

  readonly produto = this.dados.produto;
  readonly mensagemDe = mensagemDeValidacao;

  readonly form = inject(FormBuilder).nonNullable.group({
    quantidade: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(1),
      Validators.pattern(/^\d+$/)
    ]),
    observacao: ['', [Validators.maxLength(255)]]
  });

  readonly salvando = signal(false);

  salvar(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;

    const { quantidade, observacao } = this.form.getRawValue();
    this.salvando.set(true);
    this.produtoService.registrarEntrada(this.produto.id, {
      quantidade: quantidade ?? 0,
      observacao: observacao.trim() || null
    }).subscribe({
      next: movimentacao => {
        this.notificacao.sucesso('Entrada registrada.');
        this.dialogRef.close(movimentacao);
      },
      error: (err: unknown) => {
        this.salvando.set(false);
        this.notificacao.erro(aplicarErrosDoServidor(this.form, err, 'Não foi possível registrar a entrada.'));
      }
    });
  }
}
