import { Component, OnInit, computed, signal } from '@angular/core';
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

  readonly empresas = signal<Empresa[]>([]);
  readonly fornecedores = signal<Fornecedor[]>([]);

  readonly empresaSelecionadaId = signal<number | null>(null);
  readonly fornecedorSelecionadoId = signal<number | null>(null);

  readonly empresaSelecionada = computed(() => {
    const id = this.empresaSelecionadaId();
    return id ? this.empresas().find(e => e.id === id) ?? null : null;
  });

  readonly fornecedorSelecionado = computed(() => {
    const id = this.fornecedorSelecionadoId();
    return id ? this.fornecedores().find(f => f.id === id) ?? null : null;
  });

  readonly carregandoEmpresas = signal(false);
  readonly carregandoFornecedores = signal(false);

  constructor(
    private empresaService: EmpresaService,
    private fornecedorService: FornecedorService
  ) {}

  ngOnInit(): void {
    this.listarEmpresas();
    this.listarFornecedores();
  }

  listarEmpresas(): void {
    this.carregandoEmpresas.set(true);

    this.empresaService.listarTodas()
      .pipe(finalize(() => this.carregandoEmpresas.set(false)))
      .subscribe({
        next: empresas => this.empresas.set(empresas)
      });
  }

  listarFornecedores(): void {
    this.carregandoFornecedores.set(true);

    this.fornecedorService.listarTodos()
      .pipe(finalize(() => this.carregandoFornecedores.set(false)))
      .subscribe({
        next: fornecedores => this.fornecedores.set(fornecedores)
      });
  }

  selecionarEmpresaPorId(id: number | null): void {
    this.empresaSelecionadaId.set(id);
  }

  selecionarFornecedorPorId(id: number | null): void {
    this.fornecedorSelecionadoId.set(id);
  }
}
