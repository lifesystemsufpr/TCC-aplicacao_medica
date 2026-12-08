import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { EMPTY } from 'rxjs';
import { vi } from 'vitest';

import { IPacienteCompletoResponse } from '../../shared/models/IPacienteCompletoResponse';
import { Paciente } from './paciente';
import { PacientesService } from '../../services';

describe('Paciente', () => {
  let component: Paciente;
  let fixture: ComponentFixture<Paciente>;

  const pacientesServiceMock = {
    buscar: vi.fn(),
  };

  beforeEach(async () => {
    vi.clearAllMocks();

    // Não realiza chamadas HTTP reais durante o teste.
    pacientesServiceMock.buscar.mockReturnValue(EMPTY);

    await TestBed.configureTestingModule({
      imports: [Paciente],
      providers: [
        provideRouter([]),
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              paramMap: convertToParamMap({ id: '1' }),
            },
          },
        },
        {
          provide: PacientesService,
          useValue: pacientesServiceMock,
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Paciente);
    component = fixture.componentInstance;

    await fixture.whenStable();
  });

  it('deve criar o componente Paciente', () => {
    expect(component).toBeTruthy();
  });

  it('deve buscar o paciente com o ID informado na rota', () => {
    expect(pacientesServiceMock.buscar).toHaveBeenCalledWith(1);
  });

  function abrirTodos() {
    component.paciente.set({ idPaciente: 1 } as IPacienteCompletoResponse);
    fixture.detectChanges();
    const abas = fixture.nativeElement.querySelectorAll('.nav-secao button');
    expect(abas[0].textContent.trim()).toBe('Consultas');
    expect(abas[abas.length - 1].textContent.trim()).toBe('Todos');
    abas[abas.length - 1].click();
  }

  function resposta(tipo: string) {
    return TestBed.inject(HttpTestingController).expectOne(req => req.url.endsWith('/' + tipo + '/paciente/1'));
  }

  it('reúne os cinco tipos por data clínica e abre o detalhe selecionado', () => {
    expect(component.secaoSelecionada).toBe(component.secaoAcompanhamento.CONSULTAS);
    TestBed.inject(HttpTestingController).expectNone(() => true);
    abrirTodos();
    const citologia = { idExame: 1, dataRegistro: '2026-03-10', dataEdicao: '2026-12-08' };
    resposta('consultas').flush([{ idConsulta: 1, dataHora: '2026-05-10T09:30:00' }]);
    resposta('citologias').flush([citologia]);
    resposta('pcr').flush([{ idExame: 1, dataRegistro: '2026-01-10' }]);
    resposta('colposcopias').flush([{ idColposcopia: 1, dataRegistro: '2026-04-10' }]);
    resposta('procedimentos').flush([{ idProcedimento: 1, dataRegistro: '2026-02-10' }]);
    fixture.detectChanges();
    expect(component.eventos().map(e => e.tipo)).toEqual(['Consulta', 'Colposcopia', 'Citologia', 'Procedimento', 'PCR DNA HPV']);
    expect(fixture.nativeElement.querySelector('.acompanhamento-nav .botao-adicionar')).toBeNull();
    const linhas = fixture.nativeElement.querySelectorAll('.evento-historico');
    expect(linhas[0].textContent).toContain('09:30');
    expect(linhas[2].textContent).not.toContain('00:00');
    const abrir = vi.spyOn(component, 'abrirPopupCitologia').mockImplementation(() => {});
    linhas[2].click();
    expect(abrir).toHaveBeenCalledWith('visualizar', citologia);
  });

  it('identifica uma resposta parcial e permite tentar novamente antes de exibir histórico vazio', () => {
    abrirTodos();
    resposta('consultas').flush([{ idConsulta: 1, dataHora: '2026-05-10T09:30:00' }]);
    resposta('citologias').flush(null, { status: 503, statusText: 'Indisponível' });
    for (const tipo of ['pcr', 'colposcopias', 'procedimentos']) resposta(tipo).flush([]);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.aviso-historico').textContent).toContain('Citologias');
    expect(fixture.nativeElement.querySelectorAll('.evento-historico').length).toBe(1);
    fixture.nativeElement.querySelector('.aviso-historico button').click();
    for (const tipo of ['consultas', 'citologias', 'pcr', 'colposcopias', 'procedimentos']) resposta(tipo).flush([]);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.aviso-historico')).toBeNull();
    expect(fixture.nativeElement.textContent).toContain('Nenhum registro no histórico clínico.');
    TestBed.inject(HttpTestingController).verify();
  });
});
