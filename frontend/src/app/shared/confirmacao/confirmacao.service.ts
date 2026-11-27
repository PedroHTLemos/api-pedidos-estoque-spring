import { Injectable, inject } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { Observable, map } from 'rxjs';
import { ConfirmDialogComponent, ConfirmacaoOpcoes } from './confirm-dialog.component';

@Injectable({ providedIn: 'root' })
export class ConfirmacaoService {

  private readonly dialog = inject(MatDialog);

  confirmar(opcoes: ConfirmacaoOpcoes): Observable<boolean> {
    return this.dialog.open<ConfirmDialogComponent, ConfirmacaoOpcoes, boolean>(ConfirmDialogComponent, {
      data: opcoes,
      width: '420px',
      autoFocus: 'dialog',
      restoreFocus: true
    }).afterClosed().pipe(map(resultado => resultado === true));
  }
}
