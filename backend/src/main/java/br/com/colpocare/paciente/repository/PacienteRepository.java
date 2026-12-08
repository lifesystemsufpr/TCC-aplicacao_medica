package br.com.colpocare.paciente.repository;

import br.com.colpocare.paciente.domain.Paciente;
import br.com.colpocare.paciente.domain.enums.StatusPaciente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PacienteRepository extends JpaRepository<Paciente, Integer> {

    interface LinhaListagem {
        Paciente getPaciente();
        LocalDateTime getUltimaConsulta();
    }

    String FILTRO_LISTAGEM = """
            FROM Paciente p
            WHERE p.ativo = true
              AND (:status IS NULL OR p.status = :status)
              AND (:busca IS NULL OR LOWER(p.nome) LIKE LOWER(CONCAT('%', :busca, '%'))
                   OR LOWER(p.prontuario) LIKE LOWER(CONCAT('%', :busca, '%')))
            """;

    @Query(value = """
            SELECT p AS paciente,
                   (SELECT MAX(c.dataHora) FROM Consulta c WHERE c.paciente = p) AS ultimaConsulta
            """ + FILTRO_LISTAGEM, countQuery = "SELECT COUNT(p) " + FILTRO_LISTAGEM)
    Page<LinhaListagem> listarAtivos(@Param("busca") String busca,
                                     @Param("status") StatusPaciente status,
                                     Pageable pageable);

    Optional<Paciente> findByIdPacienteAndAtivoTrue(Integer idPaciente);

    boolean existsByProntuarioIgnoreCase(String prontuario);

    boolean existsByProntuarioIgnoreCaseAndIdPacienteNot(
            String prontuario,
            Integer idPaciente
    );
}