package br.com.doistech.apicondomanagersaas.service;

import br.com.doistech.apicondomanagersaas.domain.chat.Conversa;
import br.com.doistech.apicondomanagersaas.domain.condominio.Condominio;
import br.com.doistech.apicondomanagersaas.domain.ocorrencia.Ocorrencia;
import br.com.doistech.apicondomanagersaas.domain.pessoa.Pessoa;
import br.com.doistech.apicondomanagersaas.domain.pessoaUnidade.PessoaUnidade;
import br.com.doistech.apicondomanagersaas.domain.pet.Pet;
import br.com.doistech.apicondomanagersaas.domain.reserva.Reserva;
import br.com.doistech.apicondomanagersaas.domain.unidade.Unidade;
import br.com.doistech.apicondomanagersaas.domain.usuario.Usuario;
import br.com.doistech.apicondomanagersaas.domain.veiculo.Veiculo;
import br.com.doistech.apicondomanagersaas.domain.vinculo.VinculoUnidade;
import br.com.doistech.apicondomanagersaas.dto.condominio.CondominioNormalizationResponse;
import br.com.doistech.apicondomanagersaas.repository.ConversaRepository;
import br.com.doistech.apicondomanagersaas.repository.OcorrenciaRepository;
import br.com.doistech.apicondomanagersaas.repository.PessoaRepository;
import br.com.doistech.apicondomanagersaas.repository.PessoaUnidadeRepository;
import br.com.doistech.apicondomanagersaas.repository.PetRepository;
import br.com.doistech.apicondomanagersaas.repository.ReservaRepository;
import br.com.doistech.apicondomanagersaas.repository.UnidadeRepository;
import br.com.doistech.apicondomanagersaas.repository.UsuarioRepository;
import br.com.doistech.apicondomanagersaas.repository.VeiculoRepository;
import br.com.doistech.apicondomanagersaas.repository.VinculoUnidadeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CondominioNormalizationService {

    private final CondominioService condominioService;
    private final UnidadeRepository unidadeRepository;
    private final PessoaRepository pessoaRepository;
    private final PessoaUnidadeRepository pessoaUnidadeRepository;
    private final VinculoUnidadeRepository vinculoUnidadeRepository;
    private final UsuarioRepository usuarioRepository;
    private final ReservaRepository reservaRepository;
    private final VeiculoRepository veiculoRepository;
    private final PetRepository petRepository;
    private final OcorrenciaRepository ocorrenciaRepository;
    private final ConversaRepository conversaRepository;

    @Transactional
    public CondominioNormalizationResponse normalizeByCondominio(Long condominioId, boolean dryRun) {
        Condominio targetCondominio = condominioService.getEntity(condominioId);

        List<Unidade> unidades = unidadeRepository.findAllByCondominioId(condominioId);
        Set<Long> unidadeIds = collectIds(unidades);

        Map<Long, PessoaUnidade> pessoasUnidades = dedupeById(new ArrayList<>());
        mergeById(pessoasUnidades, pessoaUnidadeRepository.findAllByCondominioId(condominioId));
        if (!unidadeIds.isEmpty()) {
            mergeById(pessoasUnidades, pessoaUnidadeRepository.findAllByUnidadeIdIn(new ArrayList<>(unidadeIds)));
        }

        Map<Long, VinculoUnidade> vinculos = dedupeById(new ArrayList<>());
        mergeById(vinculos, vinculoUnidadeRepository.findAllByCondominioId(condominioId));
        if (!unidadeIds.isEmpty()) {
            mergeById(vinculos, vinculoUnidadeRepository.findAllByUnidadeIdIn(new ArrayList<>(unidadeIds)));
        }

        Set<Long> pessoaIds = new LinkedHashSet<>();
        pessoasUnidades.values().forEach(item -> {
            if (item.getPessoa() != null && item.getPessoa().getId() != null) {
                pessoaIds.add(item.getPessoa().getId());
            }
        });
        vinculos.values().forEach(item -> {
            if (item.getPessoa() != null && item.getPessoa().getId() != null) {
                pessoaIds.add(item.getPessoa().getId());
            }
        });

        Map<Long, Pessoa> pessoas = dedupeById(pessoaRepository.findAllByCondominioId(condominioId));
        if (!pessoaIds.isEmpty()) {
            mergeById(pessoas, pessoaRepository.findAllByIdIn(pessoaIds));
        }

        Set<Long> usuarioIds = new LinkedHashSet<>();
        pessoasUnidades.values().forEach(item -> {
            if (item.getUsuario() != null && item.getUsuario().getId() != null) {
                usuarioIds.add(item.getUsuario().getId());
            }
        });
        Map<Long, Usuario> usuarios = usuarioIds.isEmpty()
                ? new LinkedHashMap<>()
                : dedupeById(usuarioRepository.findAllByIdIn(usuarioIds));

        List<Reserva> reservas = vinculos.isEmpty()
                ? List.of()
                : reservaRepository.findAllByVinculoIdIn(new ArrayList<>(vinculos.keySet()));
        List<Veiculo> veiculos = pessoaIds.isEmpty()
                ? List.of()
                : veiculoRepository.findAllByPessoaIdIn(new ArrayList<>(pessoaIds));
        List<Pet> pets = unidadeIds.isEmpty()
                ? List.of()
                : petRepository.findAllByUnidadeIdIn(new ArrayList<>(unidadeIds));

        Map<Long, Ocorrencia> ocorrencias = dedupeById(new ArrayList<>());
        if (!vinculos.isEmpty()) {
            mergeById(ocorrencias, ocorrenciaRepository.findAllByMoradorVinculoIdIn(new ArrayList<>(vinculos.keySet())));
        }
        if (!unidadeIds.isEmpty()) {
            mergeById(ocorrencias, ocorrenciaRepository.findAllByUnidadeIdIn(new ArrayList<>(unidadeIds)));
        }

        List<Conversa> conversas = vinculos.isEmpty()
                ? List.of()
                : conversaRepository.findAllByMoradorVinculoIdIn(new ArrayList<>(vinculos.keySet()));

        int pessoasAtualizadas = updatePessoas(pessoas.values(), targetCondominio);
        int pessoasUnidadesAtualizadas = updatePessoaUnidades(pessoasUnidades.values(), targetCondominio);
        int vinculosAtualizados = updateVinculos(vinculos.values(), targetCondominio);
        int usuariosAtualizados = updateUsuarios(usuarios.values(), condominioId);
        int reservasAtualizadas = updateReservas(reservas, targetCondominio);
        int veiculosAtualizados = updateVeiculos(veiculos, targetCondominio);
        int petsAtualizados = updatePets(pets, targetCondominio);
        int ocorrenciasAtualizadas = updateOcorrencias(ocorrencias.values(), targetCondominio);
        int conversasAtualizadas = updateConversas(conversas, targetCondominio);

        if (!dryRun) {
            pessoaRepository.saveAll(onlyChanged(pessoas.values()));
            pessoaUnidadeRepository.saveAll(onlyChanged(pessoasUnidades.values()));
            vinculoUnidadeRepository.saveAll(onlyChanged(vinculos.values()));
            usuarioRepository.saveAll(onlyChanged(usuarios.values()));
            reservaRepository.saveAll(onlyChanged(reservas));
            veiculoRepository.saveAll(onlyChanged(veiculos));
            petRepository.saveAll(onlyChanged(pets));
            ocorrenciaRepository.saveAll(onlyChanged(ocorrencias.values()));
            conversaRepository.saveAll(onlyChanged(conversas));
        }

        return new CondominioNormalizationResponse(
                condominioId,
                dryRun,
                unidades.size(),
                pessoas.size(),
                pessoasAtualizadas,
                pessoasUnidades.size(),
                pessoasUnidadesAtualizadas,
                vinculos.size(),
                vinculosAtualizados,
                usuarios.size(),
                usuariosAtualizados,
                reservas.size(),
                reservasAtualizadas,
                veiculos.size(),
                veiculosAtualizados,
                pets.size(),
                petsAtualizados,
                ocorrencias.size(),
                ocorrenciasAtualizadas,
                conversas.size(),
                conversasAtualizadas
        );
    }

    private int updatePessoas(Collection<Pessoa> items, Condominio targetCondominio) {
        int updated = 0;
        for (Pessoa item : items) {
            if (!sameCondominio(item.getCondominio(), targetCondominio.getId())) {
                item.setCondominio(targetCondominio);
                item.setUpdatedAt(LocalDateTime.now());
                updated++;
            }
        }
        return updated;
    }

    private int updatePessoaUnidades(Collection<PessoaUnidade> items, Condominio targetCondominio) {
        int updated = 0;
        for (PessoaUnidade item : items) {
            if (!sameCondominio(item.getCondominio(), targetCondominio.getId())) {
                item.setCondominio(targetCondominio);
                item.setUpdatedAt(LocalDateTime.now());
                updated++;
            }
        }
        return updated;
    }

    private int updateVinculos(Collection<VinculoUnidade> items, Condominio targetCondominio) {
        int updated = 0;
        for (VinculoUnidade item : items) {
            if (!sameCondominio(item.getCondominio(), targetCondominio.getId())) {
                item.setCondominio(targetCondominio);
                item.setUpdatedAt(LocalDateTime.now());
                updated++;
            }
        }
        return updated;
    }

    private int updateUsuarios(Collection<Usuario> items, Long condominioId) {
        int updated = 0;
        for (Usuario item : items) {
            if (!Objects.equals(item.getCondominioId(), condominioId)) {
                item.setCondominioId(condominioId);
                updated++;
            }
        }
        return updated;
    }

    private int updateReservas(Collection<Reserva> items, Condominio targetCondominio) {
        int updated = 0;
        for (Reserva item : items) {
            if (!sameCondominio(item.getCondominio(), targetCondominio.getId())) {
                item.setCondominio(targetCondominio);
                item.setUpdatedAt(LocalDateTime.now());
                updated++;
            }
        }
        return updated;
    }

    private int updateVeiculos(Collection<Veiculo> items, Condominio targetCondominio) {
        int updated = 0;
        for (Veiculo item : items) {
            if (!sameCondominio(item.getCondominio(), targetCondominio.getId())) {
                item.setCondominio(targetCondominio);
                item.setUpdatedAt(LocalDateTime.now());
                updated++;
            }
        }
        return updated;
    }

    private int updatePets(Collection<Pet> items, Condominio targetCondominio) {
        int updated = 0;
        for (Pet item : items) {
            if (!sameCondominio(item.getCondominio(), targetCondominio.getId())) {
                item.setCondominio(targetCondominio);
                item.setUpdatedAt(LocalDateTime.now());
                updated++;
            }
        }
        return updated;
    }

    private int updateOcorrencias(Collection<Ocorrencia> items, Condominio targetCondominio) {
        int updated = 0;
        for (Ocorrencia item : items) {
            if (!sameCondominio(item.getCondominio(), targetCondominio.getId())) {
                item.setCondominio(targetCondominio);
                item.setUpdatedAt(LocalDateTime.now());
                updated++;
            }
        }
        return updated;
    }

    private int updateConversas(Collection<Conversa> items, Condominio targetCondominio) {
        int updated = 0;
        for (Conversa item : items) {
            if (!sameCondominio(item.getCondominio(), targetCondominio.getId())) {
                item.setCondominio(targetCondominio);
                item.setUpdatedAt(LocalDateTime.now());
                updated++;
            }
        }
        return updated;
    }

    private boolean sameCondominio(Condominio current, Long expectedId) {
        return current != null && Objects.equals(current.getId(), expectedId);
    }

    private Set<Long> collectIds(Collection<? extends Unidade> unidades) {
        Set<Long> ids = new LinkedHashSet<>();
        for (Unidade unidade : unidades) {
            if (unidade.getId() != null) {
                ids.add(unidade.getId());
            }
        }
        return ids;
    }

    private <T> Map<Long, T> dedupeById(Collection<T> items) {
        Map<Long, T> map = new LinkedHashMap<>();
        mergeById(map, items);
        return map;
    }

    private <T> void mergeById(Map<Long, T> target, Collection<T> items) {
        for (T item : items) {
            Long id = resolveId(item);
            if (id != null) {
                target.putIfAbsent(id, item);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private <T> Long resolveId(T item) {
        try {
            return (Long) item.getClass().getMethod("getId").invoke(item);
        } catch (ReflectiveOperationException ex) {
            return null;
        }
    }

    private <T> List<T> onlyChanged(Collection<T> items) {
        return new ArrayList<>(items);
    }
}
