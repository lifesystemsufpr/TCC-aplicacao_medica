import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { vi } from 'vitest';

import { Pacientes } from './pacientes';
import { PacientesService } from '../../services';
import { AuthService } from '../../core/auth/auth.service';

describe('Pacientes', () => {
  let component: Pacientes;
  let fixture: ComponentFixture<Pacientes>;

  const pacientesServiceMock = {
    listar: vi.fn(),
  };

  const authServiceMock = {
    getTipoUsuario: vi.fn(),
  };

  beforeEach(async () => {
    vi.clearAllMocks();

    pacientesServiceMock.listar.mockReturnValue(
      of({
        content: [],
        page: {
          number: 0,
          totalPages: 0,
          totalElements: 0,
        },
      }),
    );

    authServiceMock.getTipoUsuario.mockReturnValue(null);

    await TestBed.configureTestingModule({
      imports: [Pacientes],
      providers: [
        provideRouter([]),
        {
          provide: PacientesService,
          useValue: pacientesServiceMock,
        },
        {
          provide: AuthService,
          useValue: authServiceMock,
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Pacientes);
    component = fixture.componentInstance;

    await fixture.whenStable();
  });

  it('deve criar o componente Pacientes', () => {
    expect(component).toBeTruthy();
  });

  it('deve carregar a primeira página de pacientes', () => {
    expect(pacientesServiceMock.listar).toHaveBeenCalledWith(0, 10, '', undefined, 'asc', 'nome');
  });

  it('deve voltar ao início ao ordenar e manter a ordem nas próximas páginas', () => {
    pacientesServiceMock.listar.mockImplementation((pagina: number) => of({
      content: [],
      page: { number: pagina, totalPages: 3, totalElements: 22 },
    }));
    component.busca.set('Maria');
    component.filtrarPorTipo(component.StatusPaciente.ALTA);
    component.proximaPagina();

    const botao = fixture.nativeElement.querySelector('th button') as HTMLButtonElement;
    botao.click();
    fixture.detectChanges();
    expect(botao.parentElement?.getAttribute('aria-sort')).toBe('descending');
    expect(pacientesServiceMock.listar).toHaveBeenLastCalledWith(0, 10, 'Maria', 'ALTA', 'desc', 'nome');

    component.proximaPagina();
    expect(pacientesServiceMock.listar).toHaveBeenLastCalledWith(1, 10, 'Maria', 'ALTA', 'desc', 'nome');
    botao.click();
    expect(pacientesServiceMock.listar).toHaveBeenLastCalledWith(0, 10, 'Maria', 'ALTA', 'asc', 'nome');
  });

  it.each([
    ['Prontuário', 'prontuario', 'asc', 'desc'],
    ['Idade', 'dataNascimento', 'desc', 'asc'],
    ['Status', 'status', 'asc', 'desc'],
    ['Data da última consulta', 'ultimaConsulta', 'desc', 'asc'],
  ])('ordena %s nos dois sentidos', (titulo, campo, primeira, segunda) => {
    const botao = fixture.nativeElement.querySelector(`[aria-label="Ordenar por ${titulo}"]`);
    botao.click();
    expect(pacientesServiceMock.listar).toHaveBeenLastCalledWith(0, 10, '', undefined, primeira, campo);
    botao.click();
    expect(pacientesServiceMock.listar).toHaveBeenLastCalledWith(0, 10, '', undefined, segunda, campo);
  });

  it('deve iniciar com a lista vazia', () => {
    expect(component.pacientes()).toEqual([]);
    expect(component.totalPacientes()).toBe(0);
  });
});
