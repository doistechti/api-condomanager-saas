package br.com.doistech.apicondomanagersaas.repository;

import br.com.doistech.apicondomanagersaas.domain.veiculo.Veiculo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VeiculoRepository extends JpaRepository<Veiculo, Long> {
    List<Veiculo> findAllByCondominioId(Long condominioId);
    List<Veiculo> findAllByPessoaIdAndCondominioId(Long pessoaId, Long condominioId);
    List<Veiculo> findAllByCondominioIdAndPessoaIdIn(Long condominioId, List<Long> pessoaIds);
    List<Veiculo> findAllByPessoaIdIn(List<Long> pessoaIds);
    Optional<Veiculo> findByIdAndCondominioId(Long id, Long condominioId);

    long countByCondominioId(Long condominioId);

    // ✅ Validações simples para MORADOR (sem overengineering)
    boolean existsByCondominioIdAndPlacaIgnoreCase(Long condominioId, String placa);
    boolean existsByCondominioIdAndPlacaIgnoreCaseAndIdNot(Long condominioId, String placa, Long id);
}
