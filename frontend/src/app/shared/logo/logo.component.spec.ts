import { TestBed } from '@angular/core/testing';
import { provideZonelessChangeDetection } from '@angular/core';
import { describe, expect, it } from 'vitest';
import { LogoComponent } from './logo.component';

describe('LogoComponent', () => {
  function criar() {
    TestBed.configureTestingModule({
      imports: [LogoComponent],
      providers: [provideZonelessChangeDetection()]
    });
    const fixture = TestBed.createComponent(LogoComponent);
    fixture.detectChanges();
    return fixture;
  }

  it('mostra o nome e o subtítulo da marca', () => {
    const fixture = criar();
    const host = fixture.nativeElement as HTMLElement;

    expect(host.querySelector('.nome')?.textContent).toBe('Nexus');
    expect(host.querySelector('.subtitulo')?.textContent).toBe('GESTÃO');
  });

  it('desenha o símbolo com o N em traço e os dois círculos', () => {
    const fixture = criar();
    const host = fixture.nativeElement as HTMLElement;

    expect(host.querySelector('rect')?.getAttribute('fill')).toBe('#4F46E5');
    expect(host.querySelector('rect')?.getAttribute('rx')).toBe('8');
    expect(host.querySelector('path')?.getAttribute('d')).toBe('M10 22V10l12 12V10');
    expect(host.querySelector('path')?.getAttribute('stroke-width')).toBe('2.6');

    const circulos = Array.from(host.querySelectorAll('circle')).map(c => ({
      cx: c.getAttribute('cx'),
      cy: c.getAttribute('cy'),
      r: c.getAttribute('r')
    }));
    expect(circulos).toEqual([
      { cx: '10', cy: '10', r: '2.2' },
      { cx: '22', cy: '22', r: '2.2' }
    ]);
  });

  it('usa a variante escura por padrão e aceita a variante clara', () => {
    const fixture = criar();
    const host = fixture.nativeElement as HTMLElement;
    expect(host.querySelector('.logo')?.classList.contains('logo-clara')).toBe(false);

    fixture.componentRef.setInput('variante', 'clara');
    fixture.detectChanges();
    expect(host.querySelector('.logo')?.classList.contains('logo-clara')).toBe(true);
  });
});
