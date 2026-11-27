import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs/operators';
import { EmpresaService } from '../../services/empresa.service';
import { FornecedorService } from '../../services/fornecedor.service';
import { Empresa } from '../../models/empresa.model';
import { Fornecedor } from '../../models/fornecedor.model';
import { DocumentoPipe } from '../../pipes/documento.pipe';

@Component({
  selector: 'app-empresa-fornecedor',
  standalone: true,
  imports: [CommonModule, FormsModule, DocumentoPipe],
  templateUrl: './empresa-fornecedor.component.html',
  styleUrls: ['./empresa-fornecedor.component.css']
})
export class EmpresaFornecedorComponent implements OnInit {

  empresas: Empresa[] = [];
  fornecedores: Fornecedor[] = [];

  empresaSelecionadaId: number | null = null;
  fornecedorSelecionadoId: number | null = null;

  empresaSelecionada: Empresa | null = null;
  fornecedorSelecionado: Fornecedor | null = null;

  carregandoEmpresas = false;
  carregandoFornecedores = false;

  constructor(
    private empresaService: EmpresaService,
    private fornecedorService: FornecedorService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.listarEmpresas();
    this.listarFornecedores();
  }

  listarEmpresas(): void {
    this.carregandoEmpresas = true;

    this.empresaService.listarTodas()
      .pipe(
        finalize(() => {
          this.carregandoEmpresas = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: empresas => {
          this.empresas = empresas;
        }
      });
  }

  listarFornecedores(): void {
    this.carregandoFornecedores = true;

    this.fornecedorService.listarTodos()
      .pipe(
        finalize(() => {
          this.carregandoFornecedores = false;
          this.cdr.detectChanges();
        })
      )
      .subscribe({
        next: fornecedores => {
          this.fornecedores = fornecedores;
        }
      });
  }

  selecionarEmpresaPorId(id: number | null): void {
    this.empresaSelecionadaId = id;
    this.empresaSelecionada = id ? this.empresas.find(e => e.id === id) ?? null : null;
  }

  selecionarFornecedorPorId(id: number | null): void {
    this.fornecedorSelecionadoId = id;
    this.fornecedorSelecionado = id ? this.fornecedores.find(f => f.id === id) ?? null : null;
  }
}
