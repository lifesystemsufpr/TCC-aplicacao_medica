package br.com.colpocare.paciente.service;

import br.com.colpocare.atendimento.domain.Consulta;
import br.com.colpocare.atendimento.repository.ConsultaRepository;
import br.com.colpocare.core.exception.DuplicateResourceException;
import br.com.colpocare.core.exception.ResourceNotFoundException;
import br.com.colpocare.historico.domain.DadosGinecoObstetricos;
import br.com.colpocare.historico.domain.HistoricoIst;
import br.com.colpocare.historico.domain.HistoricoTabagismo;
import br.com.colpocare.historico.domain.SaudeSexual;
import br.com.colpocare.historico.dto.DadosGinecoObstetricosResponseDTO;
import br.com.colpocare.historico.dto.HistoricoIstResponseDTO;
import br.com.colpocare.historico.dto.HistoricoTabagismoResponseDTO;
import br.com.colpocare.historico.dto.SaudeSexualResponseDTO;
import br.com.colpocare.historico.repository.DadosGinecoObstetricosRepository;
import br.com.colpocare.historico.repository.HistoricoIstRepository;
import br.com.colpocare.historico.repository.HistoricoTabagismoRepository;
import br.com.colpocare.historico.repository.SaudeSexualRepository;
import br.com.colpocare.paciente.domain.Paciente;
import br.com.colpocare.paciente.domain.enums.StatusPaciente;
import br.com.colpocare.paciente.dto.PacienteCompletoRequestDTO;
import br.com.colpocare.paciente.dto.PacienteDetalhadoResponseDTO;
import br.com.colpocare.paciente.dto.PacienteRequestDTO;
import br.com.colpocare.paciente.dto.PacienteResponseDTO;
import br.com.colpocare.paciente.repository.PacienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PacienteService {

    private final PacienteRepository repository;
    private final ConsultaRepository consultaRepository;
    private final DadosGinecoObstetricosRepository dadosGinecoObstetricosRepository;
    private final SaudeSexualRepository saudeSexualRepository;
    private final HistoricoTabagismoRepository tabagismoRepository;
    private final HistoricoIstRepository istRepository;

    public Page<PacienteResponseDTO> listar(
            String busca,
            StatusPaciente status,
            Pageable pageable
    ) {
        String termo = busca == null || busca.isBlank() ? null : busca.trim();
        return repository.listarAtivos(termo, status, pageable)
                .map(linha -> converterParaResponse(linha.getPaciente(), linha.getUltimaConsulta()));
    }

    public PacienteDetalhadoResponseDTO buscarPorId(Integer id) {
        Paciente paciente = buscarEntidadePorId(id);

        int idade = Period.between(paciente.getDataNascimento(), LocalDate.now()).getYears();
        boolean grupoPrioritario = idade >= 25 && idade <= 64;

        List<DadosGinecoObstetricosResponseDTO> dgo = dadosGinecoObstetricosRepository
                .findByPaciente_IdPacienteOrderByIdDadosDesc(id).stream()
                .map(d -> DadosGinecoObstetricosResponseDTO.builder()
                        .idDados(d.getIdDados())
                        .idPaciente(id)
                        .numGestacao(d.getNumGestacao())
                        .numPartoNormal(d.getNumPartoNormal())
                        .numCesariana(d.getNumCesariana())
                        .numAborto(d.getNumAborto())
                        .menarca(d.getMenarca())
                        .menopausa(d.getMenopausa())
                        .build()).toList();

        List<SaudeSexualResponseDTO> ss = saudeSexualRepository
                .findByPaciente_IdPacienteOrderByIdDadosDesc(id).stream()
                .map(s -> SaudeSexualResponseDTO.builder()
                        .idDados(s.getIdDados())
                        .idPaciente(id)
                        .sexarca(s.getSexarca())
                        .mac(s.getMac())
                        .numParceiros(s.getNumParceiros())
                        .vvs(s.getVvs())
                        .build()).toList();

        List<HistoricoTabagismoResponseDTO> ht = tabagismoRepository
                .findByPaciente_IdPacienteOrderByIdHistoricoDesc(id).stream()
                .map(t -> HistoricoTabagismoResponseDTO.builder()
                        .idHistorico(t.getIdHistorico())
                        .idPaciente(id)
                        .cigarrosDia(t.getCigarrosDia())
                        .idadeInicio(t.getIdadeInicio())
                        .idadeFim(t.getIdadeFim())
                        .fumante(t.getFumante())
                        .build()).toList();

        List<HistoricoIstResponseDTO> ist = istRepository
                .findByPaciente_IdPacienteOrderByIdHistoricoDesc(id).stream()
                .map(i -> HistoricoIstResponseDTO.builder()
                        .idHistorico(i.getIdHistorico())
                        .idPaciente(id)
                        .ist(i.getIst())
                        .condilomaHpv(i.getCondilomaHpv())
                        .build()).toList();

        return PacienteDetalhadoResponseDTO.builder()
                .idPaciente(paciente.getIdPaciente())
                .nome(paciente.getNome())
                .dataNascimento(paciente.getDataNascimento())
                .idade(idade)
                .prontuario(paciente.getProntuario())
                .status(paciente.getStatus())
                .grupoPrioritario(grupoPrioritario)
                .dadosGinecoObstetricos(dgo)
                .saudeSexual(ss)
                .historicoTabagismo(ht)
                .historicoIst(ist)
                .build();
    }

    @Transactional
    public PacienteResponseDTO cadastrar(PacienteRequestDTO dto) {
        validarProntuarioParaCadastro(dto.prontuario());

        Paciente paciente = new Paciente();
        paciente.setNome(normalizarNome(dto.nome()));
        paciente.setDataNascimento(dto.dataNascimento());
        paciente.setProntuario(normalizarProntuario(dto.prontuario()));
        paciente.setStatus(dto.status());
        paciente.setAtivo(true);

        return converterParaResponse(repository.save(paciente));
    }

    @Transactional
    public PacienteResponseDTO cadastrarCompleto(PacienteCompletoRequestDTO dto) {

        PacienteResponseDTO pacienteDTO = cadastrar(dto.paciente());

        Integer idCriado = pacienteDTO.idPaciente();

        Paciente pacienteRef = repository.getReferenceById(idCriado);

        if (dto.dadosGinecoObstetricos() != null) {
            DadosGinecoObstetricos dados = new DadosGinecoObstetricos(
                    null,
                    pacienteRef,
                    dto.dadosGinecoObstetricos().numGestacao(),
                    dto.dadosGinecoObstetricos().numPartoNormal(),
                    dto.dadosGinecoObstetricos().numCesariana(),
                    dto.dadosGinecoObstetricos().numAborto(),
                    dto.dadosGinecoObstetricos().menarca(),
                    dto.dadosGinecoObstetricos().menopausa()
            );

            dadosGinecoObstetricosRepository.save(dados);
        }

        if (dto.saudeSexual() != null) {
            SaudeSexual saudeSexual = new SaudeSexual(
                    null,
                    pacienteRef,
                    dto.saudeSexual().sexarca(),
                    dto.saudeSexual().mac(),
                    dto.saudeSexual().numParceiros(),
                    dto.saudeSexual().vvs()
            );

            saudeSexualRepository.save(saudeSexual);
        }

        if (dto.historicoTabagismo() != null) {
            HistoricoTabagismo tabagismo = new HistoricoTabagismo(
                    null,
                    pacienteRef,
                    dto.historicoTabagismo().cigarrosDia(),
                    dto.historicoTabagismo().idadeInicio(),
                    dto.historicoTabagismo().idadeFim(),
                    dto.historicoTabagismo().fumante()
            );

            tabagismoRepository.save(tabagismo);
        }

        if (dto.historicoIst() != null && !dto.historicoIst().isEmpty()) {
            List<HistoricoIst> ists = dto.historicoIst()
                    .stream()
                    .map(istDto -> new HistoricoIst(
                            null,
                            pacienteRef,
                            istDto.ist(),
                            istDto.condilomaHpv()
                    ))
                    .toList();

            istRepository.saveAll(ists);
        }

        return converterParaResponse(pacienteRef);
    }

    @Transactional
    public PacienteResponseDTO atualizar(Integer id, PacienteRequestDTO dto) {
        Paciente paciente = buscarEntidadePorId(id);
        validarProntuarioParaAtualizacao(dto.prontuario(), id);

        paciente.setNome(normalizarNome(dto.nome()));
        paciente.setDataNascimento(dto.dataNascimento());
        paciente.setProntuario(normalizarProntuario(dto.prontuario()));
        paciente.setStatus(dto.status());

        return converterParaResponse(repository.save(paciente));
    }

    @Transactional
    public PacienteResponseDTO atualizarStatus(
            Integer id,
            StatusPaciente novoStatus
    ) {
        Paciente paciente = buscarEntidadePorId(id);
        paciente.setStatus(novoStatus);

        return converterParaResponse(repository.save(paciente));
    }

    @Transactional
    public void deletar(Integer id) {
        Paciente paciente = buscarEntidadePorId(id);
        paciente.setAtivo(false);

        repository.save(paciente);
    }

    private Paciente buscarEntidadePorId(Integer id) {
        return repository.findByIdPacienteAndAtivoTrue(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Paciente não encontrada ou inativa para o ID: " + id
                        )
                );
    }

    private void validarProntuarioParaCadastro(String prontuario) {
        String prontuarioNormalizado = normalizarProntuario(prontuario);

        if (repository.existsByProntuarioIgnoreCase(prontuarioNormalizado)) {
            throw new DuplicateResourceException(
                    "Já existe uma paciente cadastrada com o prontuário: "
                            + prontuarioNormalizado
            );
        }
    }

    private void validarProntuarioParaAtualizacao(
            String prontuario,
            Integer idPaciente
    ) {
        String prontuarioNormalizado = normalizarProntuario(prontuario);

        if (repository.existsByProntuarioIgnoreCaseAndIdPacienteNot(
                prontuarioNormalizado,
                idPaciente
        )) {
            throw new DuplicateResourceException(
                    "Já existe outra paciente cadastrada com o prontuário: "
                            + prontuarioNormalizado
            );
        }
    }

    private PacienteResponseDTO converterParaResponse(Paciente paciente) {
        LocalDateTime ultimaConsultaData = consultaRepository
                .findFirstByPaciente_IdPacienteOrderByDataHoraDesc(
                        paciente.getIdPaciente()
                )
                .map(Consulta::getDataHora)
                .orElse(null);

        return converterParaResponse(paciente, ultimaConsultaData);
    }

    private PacienteResponseDTO converterParaResponse(Paciente paciente, LocalDateTime ultimaConsultaData) {
        int idade = Period.between(
                paciente.getDataNascimento(),
                LocalDate.now()
        ).getYears();

        boolean grupoPrioritario = idade >= 25 && idade <= 64;

        return PacienteResponseDTO.builder()
                .idPaciente(paciente.getIdPaciente())
                .nome(paciente.getNome())
                .dataNascimento(paciente.getDataNascimento())
                .idade(idade)
                .prontuario(paciente.getProntuario())
                .status(paciente.getStatus())
                .grupoPrioritario(grupoPrioritario)
                .ultimaConsulta(ultimaConsultaData)
                .build();
    }

    private String normalizarNome(String nome) {
        return nome == null
                ? null
                : nome.trim().replaceAll("\\s+", " ");
    }

    private String normalizarProntuario(String prontuario) {
        return prontuario == null
                ? null
                : prontuario.trim();
    }
}