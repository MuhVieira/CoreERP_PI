package coreerp.lgpd.dao;

import coreerp.cliente.model.Cliente;
import coreerp.cliente.model.Endereco;
import coreerp.cliente.model.TelefoneCliente;
import coreerp.lgpd.service.CadastroParaAnonimizar;
import coreerp.lgpd.service.DadosPessoais;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import java.util.ArrayList;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Lê e troca os dados pessoais de um cliente no banco, dentro da transação de quem chama.
 *
 * <p>Grava direto nas entidades, sem passar pelo {@code ClienteService}: o CPF anônimo não tem
 * dígito verificador válido de propósito e o cliente fica sem telefone. Os telefones saem pela
 * própria lista do cliente ({@code orphanRemoval}); os endereços mantêm o identificador, porque
 * os pedidos apontam para eles.</p>
 */
public class ClientesParaAnonimizar implements CadastroParaAnonimizar {

    private final EntityManager em;

    /**
     * Cria o acesso sobre a transação aberta.
     *
     * @param em o {@link EntityManager} com a transação ativa
     */
    public ClientesParaAnonimizar(EntityManager em) {
        this.em = em;
    }

    @Override
    public DadosPessoais ler(int idCliente) {
        Cliente c = em.find(Cliente.class, idCliente, LockModeType.PESSIMISTIC_WRITE);
        if (c == null) {
            return null;
        }
        return new DadosPessoais(c.getNome(), c.getCpfCnpj(), c.getDataNascimento(),
                c.getTelefones().stream().map(TelefoneCliente::getTelefone).toList(),
                c.getEnderecos().stream().map(e -> new DadosPessoais.Endereco(e.getIdEndereco(), e.getCep(), e.getRua(),
                        e.getNumero(), e.getComplemento(), e.getBairro(), e.getCidade(), e.getUf())).toList());
    }

    @Override
    public void substituir(int idCliente, DadosPessoais anonimos) {
        Cliente c = em.find(Cliente.class, idCliente);
        c.setNome(anonimos.nome());
        c.setCpfCnpj(anonimos.cpfCnpj());
        c.setDataNascimento(anonimos.dataNascimento());
        for (TelefoneCliente telefone : new ArrayList<>(c.getTelefones())) {
            c.removerTelefone(telefone);
        }
        Map<Integer, DadosPessoais.Endereco> novos = anonimos.enderecos().stream()
                .collect(Collectors.toMap(DadosPessoais.Endereco::idEndereco, Function.identity()));
        for (Endereco e : c.getEnderecos()) {
            DadosPessoais.Endereco novo = novos.get(e.getIdEndereco());
            if (novo != null) {
                e.setCep(novo.cep());
                e.setRua(novo.rua());
                e.setNumero(novo.numero());
                e.setComplemento(novo.complemento());
                e.setBairro(novo.bairro());
                e.setCidade(novo.cidade());
                e.setUf(novo.uf());
            }
        }
    }
}
